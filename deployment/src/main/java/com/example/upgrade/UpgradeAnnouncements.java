package com.example.upgrade;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.signals.Signal;

/**
 * Where this JVM learns that a newer version exists.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1.
 */
public interface UpgradeAnnouncements {

    /**
     * The upgrade this JVM's users should move to, or {@code null}. It may
     * change on any thread.
     *
     * <p>
     * Values must be stable under {@code equals}: a value that is not equal to
     * the previous one counts as a newer upgrade, and every UI is asked again.
     *
     * @return a signal of the pending upgrade
     */
    Signal<@Nullable Upgrade> pending();

    /**
     * Called promptly when the number of UIs still served here changes: on UI
     * init, detach and move. Does nothing by default.
     *
     * <p>
     * Called on UI threads with the session locked, so it must not block;
     * counts from different sessions may arrive out of order. It is not called
     * when a UI stops counting by closing or by missing heartbeats, so an
     * implementation that publishes the count must also re-read
     * {@link Upgrades#activeUiCount()} periodically.
     *
     * @param count
     *            the UIs this JVM still serves
     */
    default void activeUisChanged(int count) {
    }
}
