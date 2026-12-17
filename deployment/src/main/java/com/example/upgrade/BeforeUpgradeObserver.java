package com.example.upgrade;

/**
 * Implemented by a route target or router layout that decides whether its user
 * can be moved to a newer version now.
 *
 * <p>
 * The observers in the UI's active route chain are asked instead of the
 * app-wide {@link UpgradeHandler}. If none of them calls
 * {@link BeforeUpgradeEvent#postpone()}, the UI is moved at once. An observer
 * that throws is logged and counts as not postponing, even if it called
 * {@code postpone()} before throwing.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1.
 */
@FunctionalInterface
public interface BeforeUpgradeObserver {

    /**
     * Called on the UI thread, with the session locked, when an upgrade becomes
     * known to the UI, or the UI is created or navigates while one is pending.
     *
     * @param event
     *            the upgrade and the means to postpone it and to carry state
     *            along
     */
    void beforeUpgrade(BeforeUpgradeEvent event);
}
