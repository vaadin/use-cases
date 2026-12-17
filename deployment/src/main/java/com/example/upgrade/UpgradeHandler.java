package com.example.upgrade;

/**
 * The app-wide decider: asked about an upgrade for views without a
 * {@link BeforeUpgradeObserver}, and told about an arrival on views without an
 * {@link AfterUpgradeObserver}.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1.
 */
public interface UpgradeHandler {

    /**
     * Decides for a UI whose active route chain has no
     * {@link BeforeUpgradeObserver}. Called on the UI thread with the session
     * locked. A handler that throws is logged and counts as not postponing.
     *
     * @param event
     *            the upgrade and the means to postpone it and to carry state
     *            along
     */
    void beforeUpgrade(BeforeUpgradeEvent event);

    /**
     * Greets a user who has just arrived on a view without an
     * {@link AfterUpgradeObserver}. Called on the UI thread with the session
     * locked. Does nothing by default.
     *
     * @param event
     *            how the user left the old version, and the state carried along
     */
    default void afterUpgrade(AfterUpgradeEvent event) {
    }
}
