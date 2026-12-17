package com.example.upgrade;

import java.util.Optional;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.server.VaadinRequest;

/**
 * How a browser is sent to the new version and recognised when it arrives.
 *
 * <p>
 * A pin may be shared by all the UIs of a session, as a cookie is shared by all
 * the tabs of a browser. Once one UI leaves and drops the pin, the others are
 * no longer routed to this version, so the engine moves them together: when one
 * UI of a session moves, every other UI of that session it tracks is moved as
 * well, with type {@link UpgradeType#FORCED}, each with its own carried state.
 * Without server push a sibling only learns of its move on its next request.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #3.
 */
public interface UpgradeRouting {

    /**
     * Tells the browser to leave: drop whatever pins it to this version, record
     * the type, reload. Called on the UI thread with the session locked, after
     * {@link CarriedStateStore#save}, also when carrying failed.
     *
     * <p>
     * Both use the UI's JavaScript queue, so the reload must be queued after
     * whatever {@code save} queued. It must not throw: the UI has already
     * stopped counting, and a failure is only logged.
     *
     * @param ui
     *            the UI that moves
     * @param type
     *            how the user leaves
     */
    void leave(UI ui, UpgradeType type);

    /**
     * The move that brought this request here, if any. Called during UI init,
     * on the request thread.
     *
     * @param request
     *            the request that creates a UI
     * @return how the user left the old version, or empty if this is not an
     *         arrival
     */
    Optional<UpgradeType> arrival(VaadinRequest request);

    /**
     * Clears the record of the move once it has been handled.
     *
     * @param ui
     *            the UI that arrived
     */
    void arrived(UI ui);
}
