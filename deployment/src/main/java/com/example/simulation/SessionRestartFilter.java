package com.example.simulation;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Plays the router of a real deployment: once a session was told to move
 * ({@link SessionRestartRouting#leave}), its next page request is served by
 * "the new version", which here means in a new session.
 * <p>
 * Only a request that loads something restarts the session. The requests of the
 * Vaadin client (UI updates, heartbeats, push), which carry the {@code v-r}
 * parameter, still reach the old session: they are the tabs that have not
 * reloaded yet.
 */
public class SessionRestartFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpSession session = request.getSession(false);
        if (session != null && "GET".equals(request.getMethod())
                && request.getParameter("v-r") == null && session.getAttribute(
                        SessionRestartRouting.MOVED) instanceof String type) {
            session.invalidate();
            request.setAttribute(SessionRestartRouting.ARRIVAL, type);
            Cookie cookie = new Cookie(SessionRestartRouting.COOKIE, type);
            cookie.setMaxAge(SessionRestartRouting.COOKIE_MAX_AGE);
            cookie.setPath("/");
            cookie.setHttpOnly(true);
            cookie.setSecure(request.isSecure());
            cookie.setAttribute("SameSite", "Lax");
            response.addCookie(cookie);
        }
        chain.doFilter(request, response);
    }
}
