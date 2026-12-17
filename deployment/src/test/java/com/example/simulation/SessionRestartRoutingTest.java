package com.example.simulation;

import jakarta.servlet.http.Cookie;

import java.util.Optional;

import com.example.upgrade.UpgradeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletService;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ViewPackages
class SessionRestartRoutingTest extends BrowserlessTest {

    private final SessionRestartRouting routing = new SessionRestartRouting();

    @ParameterizedTest
    @EnumSource(UpgradeType.class)
    void leavingMarksTheHttpSessionWithTheTypeOfTheMove(UpgradeType type) {
        // The mock browser follows the reload at once, which detaches the UI.
        WrappedSession http = VaadinSession.getCurrent().getSession();

        routing.leave(UI.getCurrent(), type);

        Object moved = http.getAttribute(SessionRestartRouting.MOVED);
        assertEquals(Optional.of(type),
                SessionRestartRouting.decode((String) moved));
    }

    @Test
    void arrivalIsReadFromTheRequestTheFilterRestarted() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(SessionRestartRouting.ARRIVAL, "user");

        assertEquals(Optional.of(UpgradeType.USER),
                routing.arrival(vaadin(request)));
    }

    @Test
    void arrivalIsReadFromTheCookieOfALaterRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("other", "x"),
                new Cookie(SessionRestartRouting.COOKIE, "forced"));

        assertEquals(Optional.of(UpgradeType.FORCED),
                routing.arrival(vaadin(request)));
    }

    @Test
    void requestWithoutARecordIsNoArrival() {
        assertEquals(Optional.empty(),
                routing.arrival(vaadin(new MockHttpServletRequest())));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "USER", "moved", "user;forced" })
    void cookieValueFromTheBrowserThatIsNoTypeIsNoArrival(String value) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie(SessionRestartRouting.COOKIE, value));

        assertEquals(Optional.empty(), routing.arrival(vaadin(request)));
    }

    private static VaadinServletRequest vaadin(MockHttpServletRequest request) {
        return new VaadinServletRequest(request,
                (VaadinServletService) VaadinServletService.getCurrent());
    }
}
