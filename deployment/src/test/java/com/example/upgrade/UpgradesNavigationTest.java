package com.example.upgrade;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.browserless.internal.MockVaadin;
import com.vaadin.browserless.mocks.MockedUI;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Re-asking after navigation, replacing and withdrawing a pending upgrade, and
 * the guards around them.
 */
@ViewPackages
class UpgradesNavigationTest extends BrowserlessTest {

    private final FakeAnnouncements announcements = new FakeAnnouncements();
    private final FakeRouting routing = new FakeRouting();
    private final FakeStore store = new FakeStore();
    private final RecordingHandler handler = new RecordingHandler();
    private final ManualScheduler scheduler = new ManualScheduler();
    private final List<String> discards = new ArrayList<>();

    @BeforeEach
    void wire() {
        Upgrades upgrades = new Upgrades(announcements, routing, store, handler,
                scheduler, scheduler.clock());
        upgrades.serviceInit(new ServiceInitEvent(VaadinService.getCurrent()));
    }

    @Test
    void navigatingToObserverViewDiscardsHandlerPostponement() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        PostponingView view = navigate(PostponingView.class);

        assertThat(discards).containsExactly("handler");
        assertThat(view.asked).hasSize(1);
        assertThat(handler.asked).hasSize(1);
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void navigatingBetweenObserverlessViewsKeepsHandlerPostponement() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        navigate(OtherPlainView.class);
        navigate(PlainView.class);

        assertThat(handler.asked).hasSize(1);
        assertThat(discards).isEmpty();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void navigatingFromObserverToPlainViewAsksHandler() {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        view.postponed().addDiscardListener(() -> discards.add("view"));

        navigate(PlainView.class);

        assertThat(discards).containsExactly("view");
        assertThat(handler.asked).hasSize(1);
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void navigatingToNonPostponingViewMovesAuto() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        AutoView view = navigate(AutoView.class);

        assertThat(view.asked).hasSize(1);
        assertThat(discards).containsExactly("handler");
        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
        assertThat(scheduler.pending()).isZero();
    }

    @Test
    void discardDropsCarrySuppliers() {
        UI ui = openUi();
        CarryingView carrying = navigate(CarryingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        assertThat(state(ui).carried()).containsOnlyKeys(CarryingView.KEY);

        navigate(PostponingView.class);

        assertThat(state(ui).carried()).isEmpty();
        assertThat(carrying.asked.getFirst().carried()).isEmpty();
    }

    @Test
    void deadlineSurvivesNavigation() {
        openUi();
        navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        scheduler.advance(Duration.ofSeconds(10));

        CarryingView view = navigate(CarryingView.class);
        assertThat(view.asked).hasSize(1);
        assertThat(scheduler.pending()).isEqualTo(1);

        scheduler.advance(Duration.ofSeconds(21));
        scheduler.runDue();
        MockVaadin.runUIQueue();

        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
    }

    @Test
    void discardedPostponementCannotProceed() {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        PostponedUpgrade discarded = view.postponed();
        navigate(PlainView.class);

        discarded.proceed();

        assertThat(routing.leaves).isEmpty();
        handler.postponed().proceed();
        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
    }

    @Test
    void newerUpgradeReplacesPending() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        Upgrade newer = new Upgrade("3.0",
                scheduler.now().plus(Duration.ofSeconds(60)));
        announce(newer);

        assertReplacedBy(newer);
    }

    @Test
    void sameVersionNewDeadlineCountsAsNewer() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        Upgrade later = upgradeIn(Duration.ofSeconds(60));
        announce(later);

        assertReplacedBy(later);
    }

    @Test
    void staleForcedMoveDoesNotActOnTheReplacement() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        announce(upgradeIn(Duration.ofSeconds(60)));

        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDueRacingCancellation();
        MockVaadin.runUIQueue();
        assertThat(routing.leaves).isEmpty();
        assertThat(scheduler.pending()).isEqualTo(1);

        scheduler.advance(Duration.ofSeconds(30));
        scheduler.runDue();
        MockVaadin.runUIQueue();
        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
    }

    @Test
    void withdrawnUpgradeDiscards() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        announce(null);

        assertThat(discards).containsExactly("handler");
        assertThat(scheduler.pending()).isZero();
        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDueRacingCancellation();
        MockVaadin.runUIQueue();
        handler.postponed().proceed();
        navigate(OtherPlainView.class);
        assertThat(routing.leaves).isEmpty();
        assertThat(handler.asked).hasSize(1);
    }

    @Test
    void arrivedUiIsNotAskedAboutThatVersion() {
        UI ui = openUi();
        state(ui).arrivedFor("2.0");
        navigate(PlainView.class);

        announce(new Upgrade("2.0", null));
        assertThat(handler.asked).isEmpty();

        Upgrade other = new Upgrade("3.0", null);
        announce(other);
        assertThat(handler.asked).singleElement()
                .extracting(BeforeUpgradeEvent::getUpgrade).isEqualTo(other);
    }

    @Test
    void heartbeatPicksUpAMissedUpgrade() {
        UI ui = openUi();
        navigate(PlainView.class);

        // Set from outside the UI, the change reaches the effect only through a
        // queued UI access, which is not run:
        // the effect missed it, as when a change races the effect's
        // registration.
        UI.setCurrent(null);
        announcements.pending.set(upgradeIn(Duration.ofSeconds(30)));
        UI.setCurrent(ui);
        assertThat(handler.asked).isEmpty();
        ui.getInternals().setLastHeartbeatTimestamp(scheduler.clock().millis());

        assertThat(handler.asked).hasSize(1);
    }

    @Test
    void throwingDeciderDoesNotPostpone() {
        openUi();
        navigate(PlainView.class);
        handler.throwing = true;

        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            announce(upgradeIn(Duration.ofSeconds(30)));

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": decider failure");
        }
        assertThat(handler.asked).hasSize(1);
        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
    }

    @Test
    void throwingDiscardListenerOnNavigationStillAsksTheNewDecider() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> {
            throw new IllegalStateException("listener failure");
        });
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            PostponingView view = navigate(PostponingView.class);

            assertThat(view.asked).hasSize(1);
            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": listener failure");
        }
        assertThat(discards).containsExactly("handler");
    }

    @Test
    void throwingDiscardListenerOnReplacementStillReplaces() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        handler.postponed().addDiscardListener(() -> {
            throw new IllegalStateException("listener failure");
        });
        handler.postponed().addDiscardListener(() -> discards.add("handler"));

        Upgrade newer = new Upgrade("3.0",
                scheduler.now().plus(Duration.ofSeconds(60)));
        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            announce(newer);

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": listener failure");
        }
        assertReplacedBy(newer);
    }

    @Test
    void deadlineMovesANavigatedUiNobodyWasAsked() {
        openUi();
        navigate(PlainView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        // An Error is not caught: it escapes between the discard and the
        // re-ask, so nobody is asked on the new view.
        handler.postponed().addDiscardListener(() -> {
            throw new ListenerError();
        });
        Throwable escaped = catchThrowable(
                () -> navigate(PostponingView.class));
        assertThat(escaped).isNotNull();
        PostponingView view = (PostponingView) UI.getCurrent().getCurrentView();
        assertThat(view.asked).isEmpty();

        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDue();
        MockVaadin.runUIQueue();

        assertThat(view.asked).hasSize(1);
        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
    }

    @Test
    void deciderThatNavigatesLeavesTheDecisionToTheNewAsk() {
        openUi();
        navigate(NavigatingView.class);

        announce(upgradeIn(Duration.ofSeconds(30)));

        PostponingView view = (PostponingView) UI.getCurrent().getCurrentView();
        assertThat(view.asked).hasSize(1);
        assertThat(routing.leaves).isEmpty();
        view.postponed().proceed();
        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
    }

    private void assertReplacedBy(Upgrade newer) {
        assertThat(discards).containsExactly("handler");
        assertThat(handler.asked).hasSize(2);
        assertThat(handler.asked.getLast().getUpgrade()).isEqualTo(newer);
        assertThat(scheduler.pending()).isEqualTo(1);

        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDue();
        MockVaadin.runUIQueue();
        assertThat(routing.leaves).isEmpty();

        scheduler.advance(Duration.ofSeconds(30));
        scheduler.runDue();
        MockVaadin.runUIQueue();
        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
    }

    private UI openUi() {
        MockVaadin.createUI(MockedUI::new, VaadinSession.getCurrent());
        return UI.getCurrent();
    }

    private static UiUpgrade state(UI ui) {
        UiUpgrade state = ComponentUtil.getData(ui, UiUpgrade.class);
        if (state == null) {
            throw new AssertionError("The engine did not see the UI");
        }
        return state;
    }

    private void announce(@Nullable Upgrade upgrade) {
        announcements.pending.set(upgrade);
        runPendingSignalsTasks();
        roundTrip();
    }

    private Upgrade upgradeIn(Duration untilDeadline) {
        return new Upgrade("2.0", scheduler.now().plus(untilDeadline));
    }

    /**
     * Thrown by a discard listener; an {@link Error}, so the engine does not
     * catch it.
     */
    private static final class ListenerError extends Error {
    }

    /**
     * The app-wide handler; postpones, as the default one does, and throws
     * after postponing when told to.
     */
    private static final class RecordingHandler implements UpgradeHandler {

        final List<BeforeUpgradeEvent> asked = new ArrayList<>();
        final List<PostponedUpgrade> postponements = new ArrayList<>();
        boolean throwing;

        @Override
        public void beforeUpgrade(BeforeUpgradeEvent event) {
            asked.add(event);
            postponements.add(event.postpone());
            if (throwing) {
                throw new IllegalStateException("decider failure");
            }
        }

        PostponedUpgrade postponed() {
            return postponements.getLast();
        }
    }
}
