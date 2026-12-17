package com.example.upgrade.notification;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import com.example.upgrade.FakeAnnouncements;
import com.example.upgrade.FakeRouting;
import com.example.upgrade.FakeStore;
import com.example.upgrade.Upgrade;
import com.example.upgrade.UpgradeType;
import com.example.upgrade.Upgrades;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.browserless.internal.MockVaadin;
import com.vaadin.browserless.mocks.MockedUI;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.server.ServiceInitEvent;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The default handler, driven by a real engine with fakes for its three seams.
 */
@ViewPackages
class NotifyingUpgradeHandlerTest extends BrowserlessTest {

    private final FakeAnnouncements announcements = new FakeAnnouncements();
    private final FakeRouting routing = new FakeRouting();
    private final FakeStore store = new FakeStore();

    @BeforeEach
    void wire() {
        var upgrades = new Upgrades(announcements, routing, store,
                new NotifyingUpgradeHandler());
        upgrades.serviceInit(new ServiceInitEvent(VaadinService.getCurrent()));
    }

    @Test
    void opensNotificationAndPostpones() {
        UI ui = openUi();

        announce(upgrade("2.0"));

        assertThat(openNotifications(ui)).singleElement()
                .isInstanceOf(UpgradeNotification.class);
        assertThat(reminder(ui)).isNull();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void updateNowProceeds() {
        UI ui = openUi();
        announce(upgrade("2.0"));

        click(ui, "update-now");

        assertThat(routing.leaves).containsExactly(UpgradeType.USER);
    }

    @Test
    void laterLeavesReminder() {
        UI ui = openUi();
        announce(upgrade("2.0"));

        click(ui, "update-later");

        assertThat(openNotifications(ui)).isEmpty();
        assertThat(reminder(ui)).isNotNull();
        assertThat(routing.leaves).isEmpty();
    }

    @Test
    void discardRemovesNotificationAndReminder() {
        UI ui = openUi();
        announce(upgrade("2.0"));
        click(ui, "update-later");

        announce(null);

        assertThat(openNotifications(ui)).isEmpty();
        assertThat(reminder(ui)).isNull();
    }

    @Test
    void discardWhileOpenRemovesNotificationWithoutReminder() {
        UI ui = openUi();
        announce(upgrade("2.0"));

        announce(null);

        assertThat(openNotifications(ui)).isEmpty();
        assertThat(reminder(ui)).isNull();
    }

    @Test
    void askedAgainAfterLaterShowsOnlyReminder() {
        UI ui = openUi();
        announce(upgrade("2.0"));
        click(ui, "update-later");

        // A new event for the same version, as after navigating away to a view
        // with observers and back.
        announce(null);
        announce(upgrade("2.0"));

        assertThat(openNotifications(ui)).isEmpty();
        assertThat(reminder(ui)).isNotNull();
        click(ui, "update-reminder");
        assertThat(openNotifications(ui)).hasSize(1);
        assertThat(reminder(ui)).isNull();
    }

    @Test
    void askedAgainWithoutLaterReopensNotification() {
        UI ui = openUi();
        announce(upgrade("2.0"));
        announce(null);

        announce(upgrade("2.0"));

        assertThat(openNotifications(ui)).hasSize(1);
        assertThat(reminder(ui)).isNull();
    }

    @Test
    void differentVersionAfterLaterOpensNotification() {
        UI ui = openUi();
        announce(upgrade("2.0"));
        click(ui, "update-later");

        announce(upgrade("3.0"));

        assertThat(openNotifications(ui)).hasSize(1);
        assertThat(reminder(ui)).isNull();
    }

    @Test
    void laterIsRememberedPerUi() {
        UI first = openUi();
        announce(upgrade("2.0"));
        click(first, "update-later");
        UI second = openUi();

        announce(null);
        announce(upgrade("2.0"));

        assertThat(openNotifications(second)).hasSize(1);
    }

    @Test
    void greetsForcedArrival() {
        assertThat(greeting(UpgradeType.FORCED))
                .isEqualTo(NotifyingUpgradeHandler.UPDATED_FORCED);
    }

    @Test
    void greetsUserArrival() {
        assertThat(greeting(UpgradeType.USER))
                .isEqualTo(NotifyingUpgradeHandler.UPDATED);
    }

    @Test
    void greetsAutoArrival() {
        assertThat(greeting(UpgradeType.AUTO))
                .isEqualTo(NotifyingUpgradeHandler.UPDATED);
    }

    private String greeting(UpgradeType type) {
        routing.arrival = type;
        UI ui = openUi();
        navigate(HomeView.class);
        MockVaadin.runUIQueue();
        roundTrip();
        Notification greeting = find(Notification.class, ui).single();
        assertThat(greeting.isOpened()).isTrue();
        assertThat(greeting.getElement().getProperty("duration", 0))
                .isEqualTo(5000);
        assertThat(greeting.getElement().getProperty("position"))
                .isEqualTo("bottom-start");
        return greeting.getElement().getProperty("text");
    }

    private UI openUi() {
        MockVaadin.createUI(MockedUI::new, VaadinSession.getCurrent());
        UI ui = UI.getCurrent();
        if (routing.arrival == null) {
            navigate(HomeView.class);
        }
        return ui;
    }

    private void announce(@Nullable Upgrade upgrade) {
        announcements.pending.set(upgrade);
        runPendingSignalsTasks();
        roundTrip();
        MockVaadin.runUIQueue();
    }

    private static Upgrade upgrade(String version) {
        return new Upgrade(version, Instant.now().plus(Duration.ofHours(1)));
    }

    private void click(UI ui, String id) {
        find(Button.class, ui).withId(id).single().click();
        MockVaadin.runUIQueue();
    }

    private @Nullable Button reminder(UI ui) {
        return find(Button.class, ui).withId("update-reminder").all().stream()
                .findFirst().orElse(null);
    }

    private List<Notification> openNotifications(UI ui) {
        return find(Notification.class, ui).all().stream()
                .filter(Notification::isOpened).toList();
    }
}
