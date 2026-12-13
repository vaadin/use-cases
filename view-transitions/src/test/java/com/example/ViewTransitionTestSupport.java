package com.example;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.internal.UIInternals;

/**
 * Lets browserless tests see whether the server asked for a view transition.
 * <p>
 * {@link UI#enableViewTransition()} sets a flag that Flow clears when it writes
 * the response to the browser. Browserless tests write no response, so the flag
 * would stay set across interactions. This helper reads it and clears it, as
 * writing the response would ({@code API-GAPS.md} #6).
 */
public final class ViewTransitionTestSupport {

    private ViewTransitionTestSupport() {
    }

    /**
     * Returns whether a view transition was requested since the last call, and
     * clears the request.
     *
     * @return {@code true} if the changes since the last call would be applied
     *         inside a view transition
     */
    public static boolean takeTransitionRequest() {
        UIInternals internals = UI.getCurrent().getInternals();
        boolean requested = internals.isViewTransitionRequested();
        internals.setViewTransitionRequested(false);
        return requested;
    }
}
