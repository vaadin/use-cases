package com.example.upgrade;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinService;

import static com.example.upgrade.MockSessions.openUi;
import static com.example.upgrade.MockSessions.openUiInNewSession;
import static com.example.upgrade.MockSessions.runQueue;
import static com.example.upgrade.MockSessions.use;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The UIs of one session share the browser's pin to this version, so a move
 * takes them all along.
 */
@ViewPackages
class UpgradesSessionTest extends BrowserlessTest {

    private static final String TYPE = "vaadin.upgrade.type";

    private final FakeAnnouncements announcements = new FakeAnnouncements();
    private final FakeRouting routing = new FakeRouting();
    private final FakeStore store = new FakeStore();
    private final RecordingHandler handler = new RecordingHandler();
    private final ManualScheduler scheduler = new ManualScheduler();
    private final List<UI> opened = new ArrayList<>();
    private Upgrades upgrades;

    @BeforeEach
    void wire() {
        upgrades = new Upgrades(announcements, routing, store, handler,
                scheduler, scheduler.clock());
        upgrades.serviceInit(new ServiceInitEvent(VaadinService.getCurrent()));
    }

    @Test
    void proceedMovesTheSessionsOtherUiForcedWithItsCarriedState() {
        UI first = tab();
        PostponingView postponing = navigate(PostponingView.class);
        UI second = tab();
        CarryingView carrying = navigate(CarryingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        assertThat(carrying.asked).hasSize(1);

        use(first);
        postponing.postponed().proceed();
        assertThat(moves()).containsExactly(Map.entry(first, UpgradeType.USER));
        runQueue(first);

        assertThat(moves()).containsExactly(Map.entry(first, UpgradeType.USER),
                Map.entry(second, UpgradeType.FORCED));
        assertThat(store.saved).containsExactly(Map.of(TYPE, "\"USER\""),
                Map.of(CarryingView.KEY, "\"draft\"", TYPE, "\"FORCED\""));
    }

    @Test
    void autoMoveTakesTheSessionsOtherUiAlong() {
        UI first = tab();
        navigate(AutoView.class);
        UI second = tab();
        navigate(CarryingView.class);

        announce(upgradeIn(Duration.ofSeconds(30)));

        assertThat(moves()).containsOnly(Map.entry(first, UpgradeType.AUTO),
                Map.entry(second, UpgradeType.FORCED));
        assertThat(store.saved).containsExactlyInAnyOrder(
                Map.of(TYPE, "\"AUTO\""),
                Map.of(CarryingView.KEY, "\"draft\"", TYPE, "\"FORCED\""));
    }

    @Test
    void siblingThatKnowsNoUpgradeIsMovedTooWithWhatItsViewCarries() {
        Upgrade upgrade = new Upgrade("2.0", null);
        announce(upgrade);
        // Arrived because of 2.0, so it is never asked about it: it knows no
        // upgrade.
        routing.arrival = UpgradeType.AUTO;
        UI arrived = tab();
        CarryingView carrying = navigate(CarryingView.class);
        routing.arrival = null;
        assertThat(carrying.asked).isEmpty();

        UI moving = tab();
        navigate(AutoView.class);
        runQueue(moving);

        assertThat(moves()).containsExactly(Map.entry(moving, UpgradeType.AUTO),
                Map.entry(arrived, UpgradeType.FORCED));
        // Asked only so that it registers what it carries: its postponement
        // does not hold it back.
        assertThat(carrying.asked).singleElement()
                .extracting(BeforeUpgradeEvent::getUpgrade).isEqualTo(upgrade);
        assertThat(store.saved).last().isEqualTo(
                Map.of(CarryingView.KEY, "\"draft\"", TYPE, "\"FORCED\""));
    }

    @Test
    void siblingThatAlreadyMovedIsNotMovedTwice() {
        UI first = tab();
        PostponingView firstView = navigate(PostponingView.class);
        UI second = tab();
        PostponingView secondView = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));

        secondView.postponed().proceed();
        runQueue(second);
        use(first);
        firstView.postponed().proceed();
        runQueue(first);
        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDueRacingCancellation();
        runQueue(first);

        assertThat(moves()).containsExactly(Map.entry(second, UpgradeType.USER),
                Map.entry(first, UpgradeType.FORCED));
    }

    @Test
    void uiOfAnotherSessionIsUntouched() {
        UI first = tab();
        PostponingView view = navigate(PostponingView.class);
        UI sibling = tab();
        navigate(PostponingView.class);
        UI otherBrowser = openUiInNewSession();
        opened.add(otherBrowser);
        PostponingView otherView = navigate(PostponingView.class);
        announce(upgradeIn(Duration.ofSeconds(30)));
        assertThat(otherView.asked).hasSize(1);

        use(first);
        view.postponed().proceed();
        runQueue(first);
        runQueue(otherBrowser);

        assertThat(moves()).containsExactly(Map.entry(first, UpgradeType.USER),
                Map.entry(sibling, UpgradeType.FORCED));
    }

    @Test
    void activeCountDropsByTwo() {
        UI first = tab();
        navigate(PostponingView.class);
        tab();
        PostponingView view = navigate(PostponingView.class);
        UI otherBrowser = openUiInNewSession();
        opened.add(otherBrowser);
        navigate(PlainView.class);
        assertThat(upgrades.activeUiCount()).isEqualTo(3);
        announce(upgradeIn(Duration.ofSeconds(30)));

        use(first);
        view.postponed().proceed();
        runQueue(first);

        assertThat(upgrades.activeUiCount()).isEqualTo(1);
        assertThat(announcements.lastCount()).isEqualTo(1);
    }

    /** Opens a tab in the session the test environment set up. */
    private UI tab() {
        UI ui = openUi();
        opened.add(ui);
        return ui;
    }

    /** Each UI told to leave, with its type, in the order they were told. */
    private List<Map.Entry<UI, UpgradeType>> moves() {
        List<Map.Entry<UI, UpgradeType>> moves = new ArrayList<>();
        for (int i = 0; i < routing.left.size(); i++) {
            moves.add(Map.entry(routing.left.get(i), routing.leaves.get(i)));
        }
        return moves;
    }

    /**
     * Announces the upgrade and lets every session the test opened react to it,
     * as their requests would.
     */
    private void announce(@Nullable Upgrade upgrade) {
        UI current = UI.getCurrent();
        announcements.pending.set(upgrade);
        runPendingSignalsTasks();
        Map<Object, UI> bySession = new LinkedHashMap<>();
        opened.forEach(ui -> bySession.putIfAbsent(ui.getSession(), ui));
        bySession.values().forEach(MockSessions::runQueue);
        // The queue of one session may have moved a UI whose siblings are now
        // queued in it.
        bySession.values().forEach(MockSessions::runQueue);
        if (current != null) {
            use(current);
        }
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
