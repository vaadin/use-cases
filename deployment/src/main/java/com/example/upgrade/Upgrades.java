package com.example.upgrade;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServiceInitListener;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.shared.Registration;

/**
 * Moves the users of this JVM to a newer version: asks each UI's deciders when
 * an upgrade is pending, moves the UI when nobody postpones, when a
 * postponement proceeds or at the deadline, and counts the UIs still served
 * here.
 *
 * <p>
 * Register it as a {@link VaadinServiceInitListener}. A JVM whose
 * {@link UpgradeAnnouncements#pending()} never has a value asks nobody and
 * moves nobody.
 *
 * <p>
 * A UI counts from its init until its detach, unless it has been told to move
 * or {@link VaadinService#isUIActive(UI)} no longer holds: it is closing or has
 * missed its heartbeats, so a tab whose browser vanished stops counting without
 * waiting for Flow to reap it. The registry is only changed on UI threads;
 * {@link #activeUiCount()} takes no session lock, so it is safe from any thread
 * at the cost of possibly lagging by one heartbeat.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1 and, for the count of UIs, #2.
 */
public final class Upgrades implements VaadinServiceInitListener {

    private static final Logger log = LoggerFactory.getLogger(Upgrades.class);

    private final UpgradeAnnouncements announcements;
    private final UpgradeRouting routing;
    private final CarriedStateStore store;
    private final UpgradeHandler handler;
    private final Scheduler scheduler;
    private final Clock clock;
    private final Set<UI> uis = ConcurrentHashMap.newKeySet();
    private final Set<UI> released = ConcurrentHashMap.newKeySet();
    private volatile @Nullable VaadinService service;

    /**
     * @param announcements
     *            where this JVM learns about a newer version, and whom it tells
     *            the active count
     * @param routing
     *            how a browser is sent to the new version
     * @param store
     *            keeps carried state while the browser reloads
     * @param handler
     *            decides for views without a {@link BeforeUpgradeObserver}
     */
    public Upgrades(UpgradeAnnouncements announcements, UpgradeRouting routing,
            CarriedStateStore store, UpgradeHandler handler) {
        this(announcements, routing, store, handler, Clock.systemUTC());
    }

    private Upgrades(UpgradeAnnouncements announcements, UpgradeRouting routing,
            CarriedStateStore store, UpgradeHandler handler, Clock clock) {
        this(announcements, routing, store, handler,
                new ExecutorScheduler(clock), clock);
    }

    Upgrades(UpgradeAnnouncements announcements, UpgradeRouting routing,
            CarriedStateStore store, UpgradeHandler handler,
            Scheduler scheduler, Clock clock) {
        this.announcements = announcements;
        this.routing = routing;
        this.store = store;
        this.handler = handler;
        this.scheduler = scheduler;
        this.clock = clock;
    }

    @Override
    public void serviceInit(ServiceInitEvent event) {
        VaadinService source = event.getSource();
        service = source;
        source.addUIInitListener(e -> init(e.getUI()));
        source.addServiceDestroyListener(e -> scheduler.shutdown());
    }

    /**
     * The UIs this JVM still serves; what a deploy tool drains to zero.
     * Lock-free and safe from any thread; see the class documentation.
     *
     * @return the number of active UIs
     */
    public int activeUiCount() {
        VaadinService current = service;
        if (current == null) {
            return 0;
        }
        int count = 0;
        for (UI ui : uis) {
            // A UI detached by another thread during the scan has no session to
            // ask about.
            if (!released.contains(ui) && ui.getSession() != null
                    && current.isUIActive(ui)) {
                count++;
            }
        }
        return count;
    }

    private void init(UI ui) {
        uis.add(ui);
        UiUpgrade upgrade = new UiUpgrade(ui, this);
        ComponentUtil.setData(ui, UiUpgrade.class, upgrade);
        ui.addDetachListener(e -> {
            upgrade.stop();
            uis.remove(ui);
            released.remove(ui);
            announcements.activeUisChanged(activeUiCount());
        });
        announcements.activeUisChanged(activeUiCount());
        // Before start: a UI that arrived because of the pending upgrade must
        // never be asked about it.
        arrival(ui).ifPresent(upgrade::arrive);
        upgrade.start();
    }

    /**
     * The move that brought the request creating this UI here, if any; none
     * when there is no current request. Routing that fails to read the request
     * is logged and counts as no arrival, so the UI still starts.
     */
    private Optional<UpgradeType> arrival(UI ui) {
        VaadinRequest request = VaadinRequest.getCurrent();
        if (request == null) {
            return Optional.empty();
        }
        try {
            return routing.arrival(request);
        } catch (RuntimeException e) {
            log.warn(
                    "Could not tell whether UI {} arrived from another version; treating it as new",
                    UiUpgrade.describe(ui), e);
            return Optional.empty();
        }
    }

    /**
     * Stops counting {@code ui}, which is about to be told to move, and reports
     * the new count at once.
     */
    void release(UI ui) {
        if (uis.contains(ui)) {
            released.add(ui);
        }
        announcements.activeUisChanged(activeUiCount());
    }

    /**
     * The other UIs of the session of {@code ui} that this engine tracks, read
     * from the engine's own registry. A scan of the registry; moves are rare
     * enough for that.
     *
     * @return the siblings, empty when {@code ui} has no session
     */
    List<UI> siblingsOf(UI ui) {
        VaadinSession session = ui.getSession();
        if (session == null) {
            return List.of();
        }
        return uis.stream().filter(
                sibling -> sibling != ui && sibling.getSession() == session)
                .toList();
    }

    /**
     * The engine's state of a tracked UI, or {@code null} for a UI it does not
     * track.
     */
    @Nullable
    UiUpgrade upgradeOf(UI ui) {
        return ComponentUtil.getData(ui, UiUpgrade.class);
    }

    UpgradeAnnouncements announcements() {
        return announcements;
    }

    UpgradeRouting routing() {
        return routing;
    }

    CarriedStateStore store() {
        return store;
    }

    UpgradeHandler handler() {
        return handler;
    }

    Scheduler scheduler() {
        return scheduler;
    }

    Clock clock() {
        return clock;
    }

    /**
     * Runs the forced moves at their deadlines; replaced by a manually driven
     * one in tests.
     */
    interface Scheduler {

        /**
         * Runs {@code task} at {@code at}, or as soon as possible if that has
         * passed.
         *
         * @return a registration that cancels the task if it has not started
         */
        Registration schedule(Runnable task, Instant at);

        /** Stops running tasks; called when the Vaadin service is destroyed. */
        default void shutdown() {
        }
    }

    /**
     * One daemon thread, {@code upgrade-deadline}, for all the forced moves of
     * this JVM. A cancelled task is removed from the queue at once, so it does
     * not hold its detached UI until the deadline. Delays are measured on the
     * same clock as the deadline checks.
     *
     * <p>
     * The thread starts with the first task and is started again after a
     * {@link #shutdown()}: one engine can be the listener of several Vaadin
     * services in turn, as a Spring bean is for every service a test starts on
     * the same application context.
     */
    static final class ExecutorScheduler implements Scheduler {

        private final Clock clock;
        private @Nullable ScheduledThreadPoolExecutor executor;

        ExecutorScheduler(Clock clock) {
            this.clock = clock;
        }

        @Override
        public synchronized Registration schedule(Runnable task, Instant at) {
            if (executor == null) {
                executor = new ScheduledThreadPoolExecutor(1, runnable -> {
                    Thread thread = new Thread(runnable, "upgrade-deadline");
                    thread.setDaemon(true);
                    return thread;
                });
                executor.setRemoveOnCancelPolicy(true);
            }
            long delay = Math.max(0,
                    Duration.between(clock.instant(), at).toMillis());
            ScheduledFuture<?> future = executor.schedule(task, delay,
                    TimeUnit.MILLISECONDS);
            return () -> future.cancel(false);
        }

        @Override
        public synchronized void shutdown() {
            if (executor != null) {
                executor.shutdownNow();
                executor = null;
            }
        }

        /**
         * Tasks waiting in the queue, cancelled ones included if they were
         * kept.
         */
        synchronized int queued() {
            return executor == null ? 0 : executor.getQueue().size();
        }
    }
}
