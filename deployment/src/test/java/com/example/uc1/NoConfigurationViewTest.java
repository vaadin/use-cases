package com.example.uc1;

import java.util.List;

import com.example.home.HomeView;
import com.example.upgrade.notification.UpgradeNotification;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

import com.vaadin.browserless.BrowserlessUIContext;
import com.vaadin.browserless.SpringBrowserlessApplicationContext;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.server.VaadinSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = { NoConfigurationView.class, HomeView.class })
class NoConfigurationViewTest extends SpringBrowserlessTest {

    /** The HTTP session attribute {@code SessionRestartRouting} sets. */
    private static final String MOVED = "com.example.simulation.SessionRestartRouting.moved";

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void showsWhenTheSessionStarted() {
        navigate(NoConfigurationView.class);

        assertEquals("UC1 — No custom configuration",
                findInView(H1.class).single().getText());
        assertEquals(
                NoConfigurationView.sessionText(VaadinSession.getCurrent()
                        .getSession().getCreationTime()),
                findInView(Span.class).withId("session-started").single()
                        .getText());
    }

    @Test
    void sessionTextNamesTheTimeInUtc() {
        assertEquals("Your server session started at 00:01:05 UTC.",
                NoConfigurationView.sessionText(65_000));
    }

    @Test
    void announcingAnUpdateShowsTheDefaultNotice() {
        navigate(NoConfigurationView.class);
        assertTrue(openNotices().isEmpty());

        test(find(Button.class).withId("announce-with-deadline").single())
                .click();

        assertEquals(1, openNotices().size(),
                "a view without hooks gets the application-wide notice");
        assertNull(movedBy(VaadinSession.getCurrent()),
                "the notice postpones the move until the user or the deadline");
    }

    @Test
    void reloadNowMovesTheSession() {
        navigate(NoConfigurationView.class);
        test(findInView(TextField.class).withId("note").single())
                .setValue("lost at the reload");
        test(find(Button.class).withId("announce-without-deadline").single())
                .click();

        test(find(Button.class).withId("update-now").single()).click();

        assertEquals("user", movedBy(VaadinSession.getCurrent()),
                "the next page request of this session starts a new one");
    }

    @Test
    void laterKeepsTheSessionAndLeavesAReminder() {
        navigate(NoConfigurationView.class);
        test(find(Button.class).withId("announce-without-deadline").single())
                .click();

        test(find(Button.class).withId("update-later").single()).click();

        assertTrue(openNotices().isEmpty());
        assertEquals(1,
                find(Button.class).withId("update-reminder").all().size());
        assertNull(movedBy(VaadinSession.getCurrent()));
    }

    @Test
    void anUpdateReachesOnlyTheTabsOfTheSessionThatAnnouncedIt() {
        try (var app = SpringBrowserlessApplicationContext.create(
                applicationContext,
                b -> b.withViewPackages(NoConfigurationView.class))) {
            var alice = app.newUser();
            BrowserlessUIContext aliceFirstTab = alice.newWindow();
            BrowserlessUIContext aliceSecondTab = alice.newWindow();
            BrowserlessUIContext bob = app.newUser().newWindow();
            for (var tab : List.of(aliceFirstTab, aliceSecondTab, bob)) {
                tab.navigate(NoConfigurationView.class);
            }

            aliceFirstTab
                    .test(aliceFirstTab.find(Button.class)
                            .withId("announce-without-deadline").single())
                    .click();

            assertEquals(1, openNotices(aliceFirstTab).size());
            assertEquals(1, openNotices(aliceSecondTab).size(),
                    "the other tab of the same session is told as well");
            assertTrue(openNotices(bob).isEmpty(),
                    "another visitor must not be asked to reload");
        }
    }

    private List<UpgradeNotification> openNotices() {
        return find(UpgradeNotification.class).all().stream()
                .filter(UpgradeNotification::isOpened).toList();
    }

    private static List<UpgradeNotification> openNotices(
            BrowserlessUIContext tab) {
        return tab.find(UpgradeNotification.class).all().stream()
                .filter(UpgradeNotification::isOpened).toList();
    }

    private static Object movedBy(VaadinSession session) {
        return session.getSession().getAttribute(MOVED);
    }
}
