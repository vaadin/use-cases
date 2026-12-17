package com.example.upgrade;

/**
 * How a user left the old version.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1.
 */
public enum UpgradeType {
    /** Nobody postponed: the UI was moved as soon as the upgrade was known. */
    AUTO,
    /**
     * A postponed upgrade was continued with
     * {@link PostponedUpgrade#proceed()}.
     */
    USER,
    /** The deadline passed while the upgrade was postponed. */
    FORCED
}
