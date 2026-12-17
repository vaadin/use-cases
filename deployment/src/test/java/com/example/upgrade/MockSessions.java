package com.example.upgrade;

import com.vaadin.browserless.internal.MockVaadin;
import com.vaadin.browserless.internal.SessionObjects;
import com.vaadin.browserless.mocks.MockedUI;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.internal.CurrentInstance;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServletService;
import com.vaadin.flow.server.VaadinSession;

/**
 * UIs for browserless tests that need more than the one session the test
 * environment sets up: a UI opened in the current session is a sibling tab of
 * the same browser, one opened in a new session is another browser.
 */
public final class MockSessions {

    private MockSessions() {
    }

    /**
     * Opens a UI in the current session, as another tab of the same browser,
     * and makes it current.
     *
     * @return the new UI
     */
    public static UI openUi() {
        MockVaadin.createUI(MockedUI::new, VaadinSession.getCurrent());
        return UI.getCurrent();
    }

    /**
     * Opens a UI in a new session, as another browser, and makes it and its
     * session current. The session is locked by the calling thread, as the one
     * the test environment sets up.
     *
     * @return the new UI
     */
    public static UI openUiInNewSession() {
        SessionObjects objects = MockVaadin.createSessionObjects(
                (VaadinServletService) VaadinService.getCurrent());
        CurrentInstance.set(VaadinRequest.class, objects.getRequest());
        VaadinSession.setCurrent(objects.getSession());
        MockVaadin.createUI(MockedUI::new, objects.getSession());
        return UI.getCurrent();
    }

    /**
     * Makes {@code ui} and its session current, so the test acts in that tab.
     *
     * @param ui
     *            the UI to act in
     */
    public static void use(UI ui) {
        VaadinSession.setCurrent(ui.getSession());
        UI.setCurrent(ui);
    }

    /**
     * Runs what was queued with {@code access} in the session of {@code ui}, as
     * the end of a request does.
     *
     * @param ui
     *            a UI of the session
     */
    public static void runQueue(UI ui) {
        MockVaadin.runUIQueue(false, ui.getSession());
    }
}
