package com.example.simulation;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionRestartFilterTest {

    private final SessionRestartFilter filter = new SessionRestartFilter();
    private final MockHttpSession session = new MockHttpSession();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final MockFilterChain chain = new MockFilterChain();

    @Test
    void pageRequestOfAMovedSessionStartsANewSessionAndRecordsTheMove()
            throws Exception {
        session.setAttribute(SessionRestartRouting.MOVED, "forced");
        MockHttpServletRequest request = request("GET");

        filter.doFilter(request, response, chain);

        assertTrue(session.isInvalid());
        assertEquals("forced",
                request.getAttribute(SessionRestartRouting.ARRIVAL));
        Cookie cookie = response.getCookie(SessionRestartRouting.COOKIE);
        assertNotNull(cookie);
        assertEquals("forced", cookie.getValue());
        assertEquals(SessionRestartRouting.COOKIE_MAX_AGE, cookie.getMaxAge());
        assertTrue(cookie.isHttpOnly());
        assertSame(request, chain.getRequest(), "the request goes on");
    }

    @Test
    void sessionThatWasNotMovedIsKept() throws Exception {
        filter.doFilter(request("GET"), response, chain);

        assertFalse(session.isInvalid());
        assertNull(response.getCookie(SessionRestartRouting.COOKIE));
    }

    @Test
    void requestsOfTheVaadinClientStayInTheOldSession() throws Exception {
        session.setAttribute(SessionRestartRouting.MOVED, "user");
        MockHttpServletRequest push = request("GET");
        push.setParameter("v-r", "push");

        filter.doFilter(push, response, chain);
        filter.doFilter(request("POST"), response, new MockFilterChain());

        assertFalse(session.isInvalid(),
                "a tab that has not reloaded yet still talks to its session");
        assertNull(response.getCookie(SessionRestartRouting.COOKIE));
    }

    @Test
    void requestWithoutSessionCreatesNone() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET",
                "/uc1");

        filter.doFilter(request, response, chain);

        assertNull(request.getSession(false));
    }

    private MockHttpServletRequest request(String method) {
        MockHttpServletRequest request = new MockHttpServletRequest(method,
                "/uc1");
        request.setSession(session);
        return request;
    }
}
