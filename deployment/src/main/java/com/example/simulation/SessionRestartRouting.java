package com.example.simulation;

import jakarta.servlet.http.Cookie;

import java.util.Locale;
import java.util.Optional;

import com.example.upgrade.UpgradeRouting;
import com.example.upgrade.UpgradeType;
import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinSession;
import com.vaadin.flow.server.WrappedSession;

/**
 * Moves a browser to a "new version" that is the same server with a new
 * session.
 * <p>
 * In an application, leaving drops what pins the browser to the old version and
 * reloads, and a router sends the reload to the new version. This app has one
 * version and no router, so leaving marks the HTTP session as moved and
 * reloads; {@link SessionRestartFilter} then ends the session on the next page
 * request and records the move in a short-lived cookie, which {@link #arrival}
 * reads. The page loads in a new session, where nothing of the old one is left,
 * as on another version.
 * <p>
 * Stand-in for a supported way to move a browser, {@code API-GAPS.md} #3.
 */
public class SessionRestartRouting implements UpgradeRouting {

    /** HTTP session attribute: the type of the move this session left by. */
    static final String MOVED = SessionRestartRouting.class.getName()
            + ".moved";

    /** Request attribute the filter sets on the request that it restarts. */
    static final String ARRIVAL = SessionRestartRouting.class.getName()
            + ".arrival";

    /** Cookie that records the move for the requests after the restart. */
    static final String COOKIE = "updated";

    /**
     * Seconds the cookie lives: long enough for every tab of the session to
     * reload. A tab opened or reloaded within that time is told about the
     * update again.
     */
    static final int COOKIE_MAX_AGE = 10;

    @Override
    public void leave(UI ui, UpgradeType type) {
        VaadinSession session = ui.getSession();
        WrappedSession http = session == null ? null : session.getSession();
        if (http != null) {
            http.setAttribute(MOVED, encode(type));
        }
        ui.getPage().reload();
    }

    /**
     * The move recorded for this request by the filter, or in the cookie of a
     * request that follows it. Anything else is no arrival.
     */
    @Override
    public Optional<UpgradeType> arrival(VaadinRequest request) {
        if (request.getAttribute(ARRIVAL) instanceof String value) {
            return decode(value);
        }
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        for (Cookie cookie : cookies) {
            if (COOKIE.equals(cookie.getName())) {
                return decode(cookie.getValue());
            }
        }
        return Optional.empty();
    }

    /**
     * Does nothing: the cookie is shared by the tabs of the browser, which all
     * move together, and expires by itself.
     */
    @Override
    public void arrived(UI ui) {
        // See the Javadoc.
    }

    static String encode(UpgradeType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }

    /** The cookie comes from the browser: an unknown value is no arrival. */
    static Optional<UpgradeType> decode(@Nullable String value) {
        if (value == null) {
            return Optional.empty();
        }
        for (UpgradeType type : UpgradeType.values()) {
            if (encode(type).equals(value)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
