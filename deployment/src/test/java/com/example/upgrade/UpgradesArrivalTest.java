package com.example.upgrade;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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

/**
 * A UI that arrives after a move: the carried state is loaded and the more
 * specific party is told.
 */
@ViewPackages
class UpgradesArrivalTest extends BrowserlessTest {

    private static final String TYPE = "vaadin.upgrade.type";
    private static final String DRAFT_JSON = "{\"title\":\"Title\",\"notes\":\"Notes\"}";

    private final FakeAnnouncements announcements = new FakeAnnouncements();
    private final FakeRouting routing = new FakeRouting();
    private final FakeStore store = new FakeStore();
    private final GreetingHandler handler = new GreetingHandler();
    private final ManualScheduler scheduler = new ManualScheduler();
    private Upgrades upgrades;

    @BeforeEach
    void wire() {
        upgrades = new Upgrades(announcements, routing, store, handler,
                scheduler, scheduler.clock());
        upgrades.serviceInit(new ServiceInitEvent(VaadinService.getCurrent()));
    }

    @Test
    void arrivalNotifiesObserversInChain() {
        store.stored.put(ArrivalView.KEY, DRAFT_JSON);
        routing.arrival = UpgradeType.FORCED;
        UI ui = openUi();

        ArrivalView view = navigate(ArrivalView.class);

        assertThat(view.arrivals).singleElement().satisfies(event -> {
            assertThat(event.getType()).isEqualTo(UpgradeType.FORCED);
            assertThat(event.getUI()).isSameAs(ui);
        });
        assertThat(view.drafts).containsExactly(
                Optional.of(new ArrivalView.Draft("Title", "Notes")));
        assertThat(handler.arrivals).isEmpty();
        assertThat(store.stored).isEmpty();
    }

    @Test
    void arrivalWithoutObserverNotifiesHandler() {
        routing.arrival = UpgradeType.USER;
        openUi();

        navigate(PlainView.class);

        assertThat(handler.arrivals).singleElement()
                .extracting(AfterUpgradeEvent::getType)
                .isEqualTo(UpgradeType.USER);
    }

    @Test
    void arrivalClearsRoutingAfterDelivery() {
        routing.arrival = UpgradeType.AUTO;
        UI ui = openUi();
        List<Integer> deliveredWhenCleared = new ArrayList<>();
        routing.onArrived = () -> deliveredWhenCleared
                .add(handler.arrivals.size());

        navigate(PlainView.class);
        navigate(OtherPlainView.class);
        navigate(ArrivalView.class);

        assertThat(routing.arrived).containsExactly(ui);
        assertThat(deliveredWhenCleared).containsExactly(1);
        assertThat(handler.arrivals).hasSize(1);
        assertThat(store.loads).isEqualTo(1);
    }

    @Test
    void storeIsLoadedAfterTheFirstNavigation() {
        routing.arrival = UpgradeType.AUTO;
        openUi();
        assertThat(store.loads).isZero();

        navigate(PlainView.class);

        assertThat(store.loads).isEqualTo(1);
    }

    @Test
    void failingObserverStillClearsTheArrival() {
        routing.arrival = UpgradeType.AUTO;
        handler.throwing = true;
        UI ui = openUi();

        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            navigate(PlainView.class);

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": greeting failure");
        }
        assertThat(routing.arrived).containsExactly(ui);
    }

    @Test
    void failingStoreStillAnnouncesTheArrival() {
        routing.arrival = UpgradeType.FORCED;
        store.failingLoad = true;
        UI ui = openUi();

        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            ArrivalView view = navigate(ArrivalView.class);

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": load failure");
            assertThat(view.drafts).containsExactly(Optional.empty());
        }
        assertThat(routing.arrived).containsExactly(ui);
    }

    @Test
    void failingArrivedStillAsksAfterTheFirstNavigation() {
        routing.arrival = UpgradeType.AUTO;
        routing.onArrived = () -> {
            throw new IllegalStateException("arrived failure");
        };
        openUi();
        announce(new Upgrade("2.0", null));

        try (LogCapture log = new LogCapture(UiUpgrade.class)) {
            navigate(PlainView.class);

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": arrived failure");
        }
        assertThat(handler.arrivals).hasSize(1);
        assertThat(handler.asked).hasSize(1);
    }

    @Test
    void failingArrivalIsNoArrival() {
        routing.failingArrival = true;

        try (LogCapture log = new LogCapture(Upgrades.class)) {
            openUi();

            assertThat(log.warnings()).singleElement().asString()
                    .endsWith(": arrival failure");
        }
        assertThat(upgrades.activeUiCount()).isEqualTo(1);
        navigate(PlainView.class);
        assertThat(store.loads).isZero();
        assertThat(handler.arrivals).isEmpty();

        announce(new Upgrade("2.0", null));
        assertThat(handler.asked).hasSize(1);
    }

    @Test
    void noArrivalNoEventsAndStoreNotLoaded() {
        store.stored.put(ArrivalView.KEY, DRAFT_JSON);
        openUi();

        ArrivalView view = navigate(ArrivalView.class);
        navigate(PlainView.class);

        assertThat(view.arrivals).isEmpty();
        assertThat(handler.arrivals).isEmpty();
        assertThat(store.loads).isZero();
        assertThat(routing.arrived).isEmpty();
        assertThat(store.stored).containsOnlyKeys(ArrivalView.KEY);
    }

    @Test
    void arrivalGuardsAgainstAskingForTheSameVersion() {
        announce(new Upgrade("2.0", null));
        routing.arrival = UpgradeType.USER;
        openUi();

        PostponingView view = navigate(PostponingView.class);
        navigate(PlainView.class);

        assertThat(view.asked).isEmpty();
        assertThat(handler.asked).isEmpty();
        assertThat(routing.leaves).isEmpty();

        Upgrade newer = new Upgrade("3.0", null);
        announce(newer);
        assertThat(handler.asked).singleElement()
                .extracting(BeforeUpgradeEvent::getUpgrade).isEqualTo(newer);
    }

    @Test
    void arrivalWithoutPendingUpgradeStillAsksAboutALaterOne() {
        routing.arrival = UpgradeType.AUTO;
        openUi();
        navigate(PlainView.class);

        announce(new Upgrade("2.0", null));

        assertThat(handler.asked).hasSize(1);
    }

    @Test
    void typeSavedWithTheStateWinsOverTheRoutings() {
        store.stored.put(TYPE, "\"FORCED\"");
        routing.arrival = UpgradeType.AUTO;
        openUi();

        ArrivalView view = navigate(ArrivalView.class);

        assertThat(view.arrivals).singleElement().satisfies(event -> {
            assertThat(event.getType()).isEqualTo(UpgradeType.FORCED);
            assertThat(event.carried(TYPE, String.class)).isEmpty();
            assertThat(event.carried(TYPE, UpgradeType.class)).isEmpty();
        });
    }

    @Test
    void garbageSavedTypeFallsBackToTheRoutings() {
        for (String garbage : List.of("\"SIDEWAYS\"", "not json", "3",
                "null")) {
            store.stored.put(TYPE, garbage);
            routing.arrival = UpgradeType.USER;
            openUi();

            ArrivalView view = navigate(ArrivalView.class);

            assertThat(view.arrivals).as(garbage).singleElement()
                    .extracting(AfterUpgradeEvent::getType)
                    .isEqualTo(UpgradeType.USER);
        }
    }

    @Test
    void nobodyIsAskedBeforeTheCarriedStateArrives() {
        store.async = true;
        routing.arrival = UpgradeType.FORCED;
        openUi();
        announce(new Upgrade("3.0",
                scheduler.now().plus(Duration.ofSeconds(30))));

        PostponingView view = navigate(PostponingView.class);
        navigate(PlainView.class);
        view = navigate(PostponingView.class);

        assertThat(view.asked).isEmpty();
        assertThat(handler.asked).isEmpty();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void restoredViewIsAskedOnceTheCarriedStateArrivesAndCanPostpone() {
        store.async = true;
        routing.arrival = UpgradeType.FORCED;
        openUi();
        announce(new Upgrade("3.0",
                scheduler.now().plus(Duration.ofSeconds(30))));
        PostponingView view = navigate(PostponingView.class);

        store.completeLoads();

        assertThat(handler.arrivals).hasSize(1);
        assertThat(view.asked).singleElement()
                .satisfies(event -> assertThat(event.getUpgrade().version())
                        .isEqualTo("3.0"));
        assertThat(handler.asked).isEmpty();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void deadlineMovesAUiWhoseCarriedStateNeverArrives() {
        store.async = true;
        routing.arrival = UpgradeType.FORCED;
        openUi();
        announce(new Upgrade("3.0",
                scheduler.now().plus(Duration.ofSeconds(30))));
        PostponingView view = navigate(PostponingView.class);

        scheduler.advance(Duration.ofSeconds(31));
        scheduler.runDue();
        MockVaadin.runUIQueue();

        assertThat(view.asked).hasSize(1);
        assertThat(routing.leaves).containsExactly(UpgradeType.FORCED);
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

    /**
     * The app-wide handler: postpones, and records the arrivals it is told
     * about.
     */
    private static final class GreetingHandler implements UpgradeHandler {

        final List<BeforeUpgradeEvent> asked = new ArrayList<>();
        final List<AfterUpgradeEvent> arrivals = new ArrayList<>();
        boolean throwing;

        @Override
        public void beforeUpgrade(BeforeUpgradeEvent event) {
            asked.add(event);
            event.postpone();
        }

        @Override
        public void afterUpgrade(AfterUpgradeEvent event) {
            arrivals.add(event);
            if (throwing) {
                throw new IllegalStateException("greeting failure");
            }
        }
    }
}
