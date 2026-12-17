package com.example.simulation;

import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import com.example.upgrade.Upgrade;
import com.example.upgrade.UpgradeAnnouncements;
import org.jspecify.annotations.Nullable;

import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.shared.SharedValueSignal;

/**
 * Announces updates that nobody deployed, to one browser session at a time.
 * <p>
 * This app runs as one public instance, so a real announcement would reload the
 * page of every visitor. The pending update is therefore kept in the visitor's
 * own {@link VaadinSession}: {@link #pending()} answers with the signal of the
 * session the calling thread works for, and the tabs of that session are the
 * only ones that learn of the update.
 * <p>
 * In an application, this is where the deploy tool's announcement arrives
 * ({@code API-GAPS.md} #1 and #7).
 */
public class SimulatedAnnouncements implements UpgradeAnnouncements {

    private static final String ATTRIBUTE = SimulatedAnnouncements.class
            .getName() + ".pending";

    private final SharedValueSignal<@Nullable Upgrade> none = new SharedValueSignal<>(
            Upgrade.class);
    private final SharedValueSignal<Integer> activeUis = new SharedValueSignal<>(
            0);
    private final AtomicInteger versions = new AtomicInteger();
    private final Clock clock;

    public SimulatedAnnouncements(Clock clock) {
        this.clock = clock;
    }

    /**
     * The update pending for the current session. The engine reads it on UI
     * threads only, where the session is current and locked; any other thread
     * is told that nothing is pending.
     */
    @Override
    public Signal<@Nullable Upgrade> pending() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null || !session.hasLock()) {
            return none;
        }
        return pendingOf(session);
    }

    @Override
    public void activeUisChanged(int count) {
        activeUis.set(count);
    }

    /**
     * The tabs this server serves, for all visitors: the number a deploy tool
     * waits for before it stops an old version.
     *
     * @return a signal of the count the engine reported last
     */
    public Signal<Integer> activeUis() {
        return activeUis;
    }

    /**
     * Announces an update to the tabs of {@code session}. Every call announces
     * another version, so the tabs are asked again.
     *
     * @param session
     *            the visitor's session, locked by the calling thread
     * @param deadlineIn
     *            how long tabs may postpone the move, or {@code null} to wait
     *            for them
     */
    public void announce(VaadinSession session, @Nullable Duration deadlineIn) {
        String version = "simulated-" + versions.incrementAndGet();
        pendingOf(session).set(new Upgrade(version,
                deadlineIn == null ? null : clock.instant().plus(deadlineIn)));
    }

    private static SharedValueSignal<@Nullable Upgrade> pendingOf(
            VaadinSession session) {
        @SuppressWarnings("unchecked")
        var pending = (SharedValueSignal<@Nullable Upgrade>) session
                .getAttribute(ATTRIBUTE);
        if (pending == null) {
            pending = new SharedValueSignal<>(Upgrade.class);
            session.setAttribute(ATTRIBUTE, pending);
        }
        return pending;
    }
}
