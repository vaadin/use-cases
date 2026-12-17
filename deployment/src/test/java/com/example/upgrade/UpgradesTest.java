package com.example.upgrade;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.browserless.internal.MockVaadin;
import com.vaadin.browserless.mocks.MockedUI;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ViewPackages
class UpgradesTest extends BrowserlessTest {

    private final FakeAnnouncements announcements = new FakeAnnouncements();
    private final FakeRouting routing = new FakeRouting();
    private final FakeStore store = new FakeStore();
    private final RecordingHandler handler = new RecordingHandler();
    private final ManualScheduler scheduler = new ManualScheduler();
    private Upgrades upgrades;

    @BeforeEach
    void wire() {
        upgrades = new Upgrades(announcements, routing, store, handler,
                scheduler, scheduler.clock());
        upgrades.serviceInit(new ServiceInitEvent(VaadinService.getCurrent()));
    }

    @Test
    void nothingPendingAsksNobody() {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        navigate(PlainView.class);
        scheduler.advance(Duration.ofDays(1));
        scheduler.runDue();
        MockVaadin.runUIQueue();

        assertThat(view.asked).isEmpty();
        assertThat(handler.asked).isEmpty();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void viewWithoutObserverAsksTheHandler() {
        UI ui = openUi();
        navigate(PlainView.class);

        Upgrade upgrade = upgradeIn(Duration.ofSeconds(30));
        announce(upgrade);

        assertThat(handler.asked).singleElement().satisfies(event -> {
            assertThat(event.getUpgrade()).isEqualTo(upgrade);
            assertThat(event.getUI()).isSameAs(ui);
        });
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void observerInChainIsAskedInsteadOfHandler() {
        openUi();
        PostponingView view = navigate(PostponingView.class);

        Upgrade upgrade = upgradeIn(Duration.ofSeconds(30));
        announce(upgrade);

        assertThat(view.asked).singleElement()
                .extracting(BeforeUpgradeEvent::getUpgrade).isEqualTo(upgrade);
        assertThat(handler.asked).isEmpty();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void nobodyPostponesMovesAuto() {
        UI ui = openUi();
        AutoView view = navigate(AutoView.class);

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(view.asked).hasSize(1);
        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
        assertThat(routing.left).containsExactly(ui);
        assertThat(scheduler.pending()).isZero();
    }

    @Test
    void proceedMovesUser() {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));

        view.postponed().proceed();

        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
        assertThat(scheduler.pending()).isZero();
    }

    @Test
    void deadlineMovesForced() {
        openUi();
        navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        scheduler.advance(Duration.ofSeconds(29));
        scheduler.runDue();
        MockVaadin.runUIQueue();
        assertThat(routing.leaves).isEmpty();

        scheduler.advance(Duration.ofSeconds(2));
        scheduler.runDue();
        MockVaadin.runUIQueue();
        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
    }

    @Test
    void noDeadlineWaitsForProceed() {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        announce(new Upgrade("2.0", null));

        assertThat(scheduler.pending()).isZero();
        scheduler.advance(Duration.ofDays(30));
        scheduler.runDue();
        MockVaadin.runUIQueue();
        assertThat(routing.leaves).isEmpty();

        view.postponed().proceed();
        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
    }

    @Test
    void proceedTwiceMovesOnce() {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));

        view.postponed().proceed();
        view.postponed().proceed();
        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDueRacingCancellation();
        MockVaadin.runUIQueue();

        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
    }

    @Test
    void proceedAfterDeadlineDoesNothing() {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDue();
        MockVaadin.runUIQueue();

        view.postponed().proceed();

        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
    }

    @Test
    void deadlineInThePastStillAsksThenMoves() {
        openUi();
        PostponingView postponing = navigate(PostponingView.class);

        announce(upgradeIn(Duration.ofSeconds(-5)));

        assertThat(postponing.asked).hasSize(1);
        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);

        openUi();
        AutoView auto = navigate(AutoView.class);

        assertThat(auto.asked).hasSize(1);
        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED,
                UpgradeType.AUTO);
        assertThat(scheduler.pending()).isZero();
    }

    @Test
    void detachedUiIsNotMovedAtDeadline() {
        UI ui = openUi();
        navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        VaadinSession session = ui.getSession();

        session.removeUI(ui);
        scheduler.advance(Duration.ofSeconds(31));

        assertThatCode(() -> {
            scheduler.runDueRacingCancellation();
            MockVaadin.runUIQueue(false, session);
        }).doesNotThrowAnyException();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void uiCreatedWhilePendingIsAsked() {
        Upgrade upgrade = upgradeIn(Duration.ofSeconds(30));
        announce(upgrade);

        openUi();
        assertThat(handler.asked).isEmpty();

        PostponingView view = navigate(PostponingView.class);
        assertThat(view.asked).singleElement()
                .extracting(BeforeUpgradeEvent::getUpgrade).isEqualTo(upgrade);
        assertThat(handler.asked).isEmpty();
    }

    @Test
    void proceedOffTheUiThreadIsRefused() throws Exception {
        openUi();
        PostponingView view = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));

        CompletableFuture<Void> elsewhere = CompletableFuture
                .runAsync(() -> view.postponed().proceed());

        assertThatThrownBy(elsewhere::join)
                .hasCauseInstanceOf(IllegalStateException.class)
                .hasMessageContaining("UI thread");
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void movedUiStopsCounting() {
        // Another browser: a UI of the same session would be moved along.
        openUi();
        MockSessions.openUiInNewSession();
        navigate(AutoView.class);
        assertThat(upgrades.activeUiCount()).isEqualTo(2);
        List<Integer> countAtLeave = new ArrayList<>();
        List<Integer> reportedAtLeave = new ArrayList<>();
        routing.onLeave = type -> {
            countAtLeave.add(upgrades.activeUiCount());
            reportedAtLeave.add(announcements.lastCount());
        };

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(routing.leaves).containsExactly(UpgradeType.AUTO);
        assertThat(countAtLeave).containsExactly(1);
        assertThat(reportedAtLeave).containsExactly(1);
        assertThat(upgrades.activeUiCount()).isEqualTo(1);
    }

    @Test
    void closingAndSilentUisDoNotCount() {
        // The timeout of VaadinService.isUIActive: a little over three missed
        // heartbeats.
        long maxAge = (long) (VaadinService.getCurrent()
                .getDeploymentConfiguration().getHeartbeatInterval() * 3.1)
                * 1000;
        UI closing = openUi();
        UI stale = openUi();
        UI recent = openUi();
        UI gone = openUi();
        openUi();
        assertThat(upgrades.activeUiCount()).isEqualTo(5);
        assertThat(announcements.counts).containsExactly(1, 2, 3, 4, 5);

        closing.close();
        long now = System.currentTimeMillis();
        stale.getInternals().setLastHeartbeatTimestamp(now - maxAge - 1000);
        recent.getInternals().setLastHeartbeatTimestamp(now - maxAge + 5000);
        assertThat(upgrades.activeUiCount()).isEqualTo(3);

        UI.setCurrent(gone);
        gone.getSession().removeUI(gone);
        assertThat(upgrades.activeUiCount()).isEqualTo(2);
        assertThat(announcements.lastCount()).isEqualTo(2);
    }

    private UI openUi() {
        MockVaadin.createUI(MockedUI::new, VaadinSession.getCurrent());
        return UI.getCurrent();
    }

    private void announce(@Nullable Upgrade upgrade) {
        announcements.pending.set(upgrade);
        runPendingSignalsTasks();
        roundTrip();
    }

    private Upgrade upgradeIn(Duration untilDeadline) {
        return new Upgrade("2.0", scheduler.now().plus(untilDeadline));
    }

    /** The app-wide handler; postpones, as the default one does. */
    private static final class RecordingHandler implements UpgradeHandler {

        final List<BeforeUpgradeEvent> asked = new ArrayList<>();

        @Override
        public void beforeUpgrade(BeforeUpgradeEvent event) {
            asked.add(event);
            event.postpone();
        }
    }
}
