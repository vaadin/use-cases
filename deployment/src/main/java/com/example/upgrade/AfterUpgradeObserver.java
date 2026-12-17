package com.example.upgrade;

/**
 * Implemented by a route target or router layout that wants to know its user
 * has just arrived from the old version.
 *
 * <p>
 * When the active route chain has observers, only they are told; otherwise the
 * {@link UpgradeHandler} is.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1.
 */
@FunctionalInterface
public interface AfterUpgradeObserver {

    /**
     * Called once on the UI thread, with the session locked, in the first UI
     * created after a move, after its first navigation has finished and the
     * carried state has been loaded. That can be after the view was first
     * shown.
     *
     * @param event
     *            how the user left the old version, and the state carried along
     */
    void afterUpgrade(AfterUpgradeEvent event);
}
