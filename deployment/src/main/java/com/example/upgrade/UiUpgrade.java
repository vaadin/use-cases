package com.example.upgrade;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.function.SerializableSupplier;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.shared.Registration;
import com.vaadin.flow.signals.Signal;

/**
 * One UI's way through an upgrade: learns about it, asks the deciders once the
 * UI has navigated and again after each navigation, follows a replaced or
 * withdrawn upgrade, and moves the UI, with its carried state, when nobody
 * postpones, when the postponement proceeds or at the deadline. A move takes
 * the other UIs of the same session along, since they share the browser's pin
 * to this version. In a UI that arrived from the old version, it loads the
 * carried state after the first navigation and announces the arrival, and asks
 * nobody until it has. Everything but the scheduled deadline runs on the UI
 * thread.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1 and, for moving the tabs of a session
 * together, #5.
 */
final class UiUpgrade {

    private static final Logger log = LoggerFactory.getLogger(UiUpgrade.class);

    private final UI ui;
    private final Upgrades upgrades;
    private final List<Registration> registrations = new ArrayList<>();
    private @Nullable String arrivedFor;
    private @Nullable UpgradeType arrival;
    private boolean arrivalOutstanding;
    private @Nullable Upgrade upgrade;
    private @Nullable BeforeUpgradeEvent asked;
    private @Nullable Postponement postponement;
    private boolean handlerAsked;
    private @Nullable Registration forcedMove;
    private boolean moved;

    UiUpgrade(UI ui, Upgrades upgrades) {
        this.ui = ui;
        this.upgrades = upgrades;
    }

    /**
     * Starts watching the pending upgrade. The UI is attached at its init, so
     * the effect runs at once.
     *
     * <p>
     * An effect can miss an upgrade that another thread sets concurrently,
     * between the effect's first read and its registration as a dependent. The
     * pending upgrade is therefore read again right after binding and on every
     * heartbeat, which bounds the delay to one heartbeat interval;
     * {@link #offer} ignores an upgrade it already knows.
     */
    void start() {
        registrations.add(ui.addAfterNavigationListener(e -> navigated()));
        registrations.add(Signal.effect(ui, () -> {
            Upgrade pending = upgrades.announcements().pending().get();
            Signal.untracked(() -> {
                offer(pending);
                return null;
            });
        }));
        registrations.add(ui.addHeartbeatListener(e -> recheck()));
        recheck();
    }

    /** Stops watching and cancels the forced move; the UI has detached. */
    void stop() {
        registrations.forEach(Registration::remove);
        registrations.clear();
        cancelForcedMove();
    }

    /**
     * Marks this UI as having just arrived because of {@code version}: it is
     * never asked about that version, so a browser that lands on a replica
     * still serving the old version does not reload in a loop.
     */
    void arrivedFor(String version) {
        arrivedFor = version;
    }

    /**
     * Marks this UI as created by a browser that has just moved here with
     * {@code type}: after its first navigation the carried state is loaded and
     * the arrival announced. It is never asked about the version pending now,
     * which is the one it moved for. Call before {@link #start()}.
     */
    void arrive(UpgradeType type) {
        arrival = type;
        arrivalOutstanding = true;
        Upgrade pending = upgrades.announcements().pending().peek();
        if (pending != null) {
            arrivedFor(pending.version());
        }
    }

    /**
     * Whether this UI has been told to move, so that it is not moved again as
     * another UI's sibling.
     */
    boolean hasMoved() {
        return moved;
    }

    /**
     * Moves this UI because another UI of its session moved for {@code reason}:
     * {@link UpgradeType#FORCED}, with its own carried state, whether or not it
     * knows of an upgrade. A UI that has navigated but has not been asked, as
     * when the announcement has not reached it yet, is asked first only so that
     * its deciders register what they carry; a postponement does not hold it
     * back. It does not take its siblings along in turn.
     */
    void moveAlong(@Nullable Upgrade reason) {
        if (moved) {
            return;
        }
        if (reason != null && asked == null && hasNavigated()) {
            askDeciders(reason, observers());
        }
        move(UpgradeType.FORCED, false);
    }

    /**
     * The {@code carry} suppliers registered by the deciders of the current
     * ask, read right before the move.
     */
    Map<String, SerializableSupplier<?>> carried() {
        BeforeUpgradeEvent event = asked;
        return event == null ? Map.of() : event.carried();
    }

    private void recheck() {
        offer(upgrades.announcements().pending().peek());
    }

    /**
     * Follows the pending upgrade: a first one is learned, a different one
     * replaces the known one, none withdraws it. An upgrade equal to the known
     * one changes nothing.
     */
    private void offer(@Nullable Upgrade pending) {
        Upgrade relevant = pending != null
                && pending.version().equals(arrivedFor) ? null : pending;
        if (moved || Objects.equals(relevant, upgrade)) {
            return;
        }
        if (upgrade != null) {
            log.debug("UI {}: {} {}", describe(ui), upgrade,
                    relevant == null ? "withdrawn" : "replaced by " + relevant);
            discard();
            cancelForcedMove();
        }
        upgrade = relevant;
        if (relevant == null) {
            return;
        }
        log.debug("UI {} learned of {} (deadline {})", describe(ui),
                relevant.version(),
                relevant.deadline() == null ? "none" : relevant.deadline());
        scheduleForcedMove(relevant);
        if (hasNavigated() && !waitingForArrival(relevant)) {
            ask(relevant, observers());
        }
    }

    /**
     * Applies the navigation rules: observers in the new chain are asked in
     * place of whoever made the current postponement; a chain without observers
     * keeps the handler's postponement, and hands one made by observers back to
     * the handler.
     */
    private void navigated() {
        UpgradeType arrived = arrival;
        if (arrived != null) {
            arrival = null;
            loadCarried(arrived);
            if (!arrivalOutstanding) {
                // Announced at once: the announcement asked about any pending
                // upgrade.
                return;
            }
        }
        Upgrade pending = upgrade;
        if (pending == null || moved || waitingForArrival(pending)) {
            return;
        }
        List<BeforeUpgradeObserver> observers = observers();
        if (asked != null && observers.isEmpty() && handlerAsked) {
            return;
        }
        discard();
        ask(pending, observers);
    }

    /**
     * A UI that arrived asks nobody until its carried state has been loaded and
     * the arrival announced, so the view that restores the state is the one
     * asked. The deadline is never held back by a load that does not come back.
     */
    private boolean waitingForArrival(Upgrade pending) {
        return arrivalOutstanding && !deadlinePassed(pending);
    }

    /**
     * The active route chain is empty until the first navigation has finished.
     */
    private boolean hasNavigated() {
        return !ui.getActiveRouterTargetsChain().isEmpty();
    }

    private List<BeforeUpgradeObserver> observers() {
        return ui.getActiveRouterTargetsChain().stream()
                .filter(BeforeUpgradeObserver.class::isInstance)
                .map(BeforeUpgradeObserver.class::cast).toList();
    }

    private void ask(Upgrade pending, List<BeforeUpgradeObserver> observers) {
        BeforeUpgradeEvent event = askDeciders(pending, observers);
        if (asked != event) {
            // A decider navigated while being asked; the ask that navigation
            // made has decided.
            return;
        }
        if (!event.isPostponed()) {
            move(UpgradeType.AUTO, true);
        } else if (deadlinePassed(pending)) {
            move(UpgradeType.FORCED, true);
        }
    }

    /**
     * Asks the observers, or the handler if there are none, and keeps their
     * answer as the current ask.
     */
    private BeforeUpgradeEvent askDeciders(Upgrade pending,
            List<BeforeUpgradeObserver> observers) {
        Postponement current = new Postponement();
        BeforeUpgradeEvent event = new BeforeUpgradeEvent(ui, pending, current);
        asked = event;
        postponement = current;
        handlerAsked = observers.isEmpty();
        log.debug("Asking {} about {} in UI {}",
                handlerAsked ? "the handler" : observers, pending,
                describe(ui));
        if (handlerAsked) {
            decide(upgrades.handler()::beforeUpgrade, upgrades.handler(),
                    event);
        } else {
            observers.forEach(observer -> decide(observer::beforeUpgrade,
                    observer, event));
        }
        return event;
    }

    /**
     * Asks one decider. One that throws is logged and counts as not postponing,
     * so a broken view cannot hold its user back; the others are still asked.
     */
    private void decide(BeforeUpgradeObserver decision, Object decider,
            BeforeUpgradeEvent event) {
        boolean postponedBefore = event.isPostponed();
        try {
            decision.beforeUpgrade(event);
        } catch (RuntimeException e) {
            log.warn("{} failed deciding on {} in UI {}; not postponing",
                    decider, event.getUpgrade(), describe(ui), e);
            event.restorePostponed(postponedBefore);
        }
    }

    /**
     * Drops the current ask: its postponement no longer applies and its
     * {@code carry} suppliers are forgotten.
     */
    private void discard() {
        Postponement current = postponement;
        BeforeUpgradeEvent event = asked;
        postponement = null;
        asked = null;
        handlerAsked = false;
        if (event != null) {
            event.carried().clear();
        }
        if (current != null) {
            current.discard();
        }
    }

    private boolean deadlinePassed(Upgrade pending) {
        Instant deadline = pending.deadline();
        return deadline != null
                && !deadline.isAfter(upgrades.clock().instant());
    }

    /**
     * Schedules the move at the deadline, unless it has already passed: then
     * the move follows the ask, in the same UI access. The deadline belongs to
     * the upgrade, so only the move or another upgrade cancels it.
     */
    private void scheduleForcedMove(Upgrade pending) {
        Instant deadline = pending.deadline();
        if (deadline == null || deadlinePassed(pending)) {
            return;
        }
        log.debug("Scheduling forced move of UI {} at {}", describe(ui),
                deadline);
        forcedMove = upgrades.scheduler()
                .schedule(() -> deadlineReached(pending), deadline);
    }

    /**
     * Runs on the scheduler thread. A UI that is gone by then, whether before
     * the access or while it was queued, runs the detach handler instead of
     * throwing {@link com.vaadin.flow.component.UIDetachedException}.
     */
    private void deadlineReached(Upgrade due) {
        ui.accessLater(() -> forceMove(due),
                () -> log.debug("UI {} already detached at its forced move",
                        describe(ui)))
                .run();
    }

    /**
     * A task whose cancellation raced its start may run for an upgrade that has
     * since been withdrawn or replaced; it then does nothing, and leaves the
     * timer of the current upgrade alone.
     */
    private void forceMove(Upgrade due) {
        if (!due.equals(upgrade)) {
            log.debug(
                    "UI {}: forced move for {} is stale, the pending upgrade is {}",
                    describe(ui), due, upgrade);
            return;
        }
        // Not navigated yet: the first navigation asks, then moves at once
        // since the deadline has passed.
        if (!hasNavigated()) {
            return;
        }
        if (asked != null) {
            move(UpgradeType.FORCED, true);
        } else {
            // Navigated but nobody asked, as after a failure between discarding
            // and re-asking: ask now, which moves at
            // once since the deadline has passed.
            ask(due, observers());
        }
    }

    /**
     * Moves this UI: stops counting it, saves its carried state and tells the
     * browser to leave. Carrying can never stop the move, not even with an
     * {@link Error}: the browser is told to leave whatever happened while
     * carrying.
     *
     * @param withSiblings
     *            whether to take the other UIs of the session along, each in
     *            its own UI access
     */
    private void move(UpgradeType type, boolean withSiblings) {
        if (moved) {
            return;
        }
        moved = true;
        cancelForcedMove();
        log.debug("Moving UI {} ({})", describe(ui), type);
        // The browser may unload towards the new version, so this JVM might
        // never see the detach: stop counting now.
        upgrades.release(ui);
        try {
            saveCarried(type);
        } finally {
            leave(type);
            if (withSiblings) {
                moveSiblings();
            }
        }
    }

    /**
     * Saves the values of the current ask's suppliers, with the type of the
     * move, so the store always sees the move and can drop stale state. A
     * failing store is logged; the move goes on.
     */
    private void saveCarried(UpgradeType type) {
        Map<String, String> state = new LinkedHashMap<>(
                CarriedState.write(ui, carried()));
        state.put(CarriedState.TYPE_KEY, CarriedState.writeType(type));
        try {
            upgrades.store().save(ui, state);
        } catch (RuntimeException e) {
            log.warn(
                    "Could not save the state carried by UI {}; moving without it",
                    describe(ui), e);
        }
    }

    /**
     * Tells the browser to leave. Routing that fails is logged: the UI is
     * already released, nothing else can be done.
     */
    private void leave(UpgradeType type) {
        try {
            upgrades.routing().leave(ui, type);
        } catch (RuntimeException e) {
            log.error("Could not tell UI {} to leave ({})", describe(ui), type,
                    e);
        }
    }

    /**
     * Moves the other UIs of this session that have not moved: the browser's
     * pin to this version is gone, so a tab left behind would lose its work on
     * its next request. Each is moved in its own access, so its changes are
     * pushed to it; on this UI's thread the accesses run when the session is
     * unlocked.
     */
    private void moveSiblings() {
        Upgrade reason = upgrade;
        for (UI sibling : upgrades.siblingsOf(ui)) {
            UiUpgrade along = upgrades.upgradeOf(sibling);
            if (along == null || along.hasMoved()) {
                continue;
            }
            log.debug("Moving UI {} along with UI {}", describe(sibling),
                    describe(ui));
            sibling.accessLater(() -> along.moveAlong(reason),
                    () -> log.debug("UI {} detached before moving along",
                            describe(sibling)))
                    .run();
        }
    }

    /**
     * Loads the carried state, then tells the observers of the route chain as
     * it is when the state arrives, or the handler if there are none, and
     * finally clears the record of the move. A store that fails is logged and
     * the arrival is announced without state; routing that fails to clear the
     * record is logged.
     */
    private void loadCarried(UpgradeType type) {
        try {
            upgrades.store().load(ui, state -> announceArrival(type, state));
        } catch (RuntimeException e) {
            log.warn(
                    "Could not load the state carried to UI {}; announcing the arrival without it",
                    describe(ui), e);
            announceArrival(type, Map.of());
        }
    }

    /**
     * The type of the move is the one saved with the state, since it is per
     * tab, else the one the routing recorded. Once the arrival is announced,
     * the UI asks about a pending upgrade it learned of in the meantime.
     */
    private void announceArrival(UpgradeType recorded,
            Map<String, String> state) {
        UpgradeType type = CarriedState.readType(state).orElse(recorded);
        AfterUpgradeEvent event = new AfterUpgradeEvent(ui, type,
                CarriedState.withoutReserved(state));
        List<AfterUpgradeObserver> observers = ui.getActiveRouterTargetsChain()
                .stream().filter(AfterUpgradeObserver.class::isInstance)
                .map(AfterUpgradeObserver.class::cast).toList();
        log.debug("Telling {} about the arrival ({}) of UI {}",
                observers.isEmpty() ? "the handler" : observers, type,
                describe(ui));
        if (observers.isEmpty()) {
            tell(upgrades.handler()::afterUpgrade, upgrades.handler(), event);
        } else {
            observers.forEach(
                    observer -> tell(observer::afterUpgrade, observer, event));
        }
        try {
            upgrades.routing().arrived(ui);
        } catch (RuntimeException e) {
            // Runs inside the first navigation, ahead of the ask that follows
            // it: a failure must not skip that ask.
            log.warn("Could not clear the record of the move of UI {}",
                    describe(ui), e);
        }
        arrivalOutstanding = false;
        Upgrade pending = upgrade;
        if (pending != null && !moved && asked == null && hasNavigated()) {
            ask(pending, observers());
        }
    }

    /**
     * Tells one party about the arrival. One that throws is logged, so the
     * others are told and the move is cleared.
     */
    private void tell(AfterUpgradeObserver party, Object target,
            AfterUpgradeEvent event) {
        try {
            party.afterUpgrade(event);
        } catch (RuntimeException e) {
            log.warn("{} failed on the arrival of UI {}", target, describe(ui),
                    e);
        }
    }

    private void cancelForcedMove() {
        if (forcedMove != null) {
            forcedMove.remove();
            forcedMove = null;
        }
    }

    /**
     * Session and UI id, so UIs of different sessions (all numbered from 0) can
     * be told apart in the log.
     */
    static String describe(UI ui) {
        var session = ui.getSession();
        return (session == null ? "-"
                : Integer.toHexString(System.identityHashCode(session))) + "/"
                + ui.getUIId();
    }

    /** The postponement handed to the deciders of one ask. */
    private final class Postponement implements PostponedUpgrade {

        private final List<SerializableRunnable> discardListeners = new ArrayList<>();
        private boolean discarded;

        @Override
        public void proceed() {
            VaadinSession session = ui.getSession();
            if (session != null && !session.hasLock()) {
                throw new IllegalStateException(
                        "PostponedUpgrade.proceed() must be called on the UI thread, with the session locked");
            }
            if (discarded) {
                log.debug("UI {}: proceed on a discarded postponement ignored",
                        describe(ui));
                return;
            }
            move(UpgradeType.USER, true);
        }

        @Override
        public Registration addDiscardListener(SerializableRunnable listener) {
            discardListeners.add(listener);
            return () -> discardListeners.remove(listener);
        }

        private void discard() {
            discarded = true;
            List<SerializableRunnable> listeners = List
                    .copyOf(discardListeners);
            discardListeners.clear();
            for (SerializableRunnable listener : listeners) {
                try {
                    listener.run();
                } catch (RuntimeException e) {
                    // A failing listener must not stop the re-ask, the
                    // replacement or the move that follows.
                    log.warn("Discard listener failed in UI {}", describe(ui),
                            e);
                }
            }
        }
    }
}
