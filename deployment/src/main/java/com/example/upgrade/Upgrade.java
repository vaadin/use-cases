package com.example.upgrade;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

/**
 * A newer version this JVM's users should move to.
 *
 * <p>
 * Two values are the same upgrade only when they are equal: the same version
 * with another deadline counts as a newer upgrade.
 *
 * @param version
 *            the version users move to
 * @param deadline
 *            when users who postponed the move are moved anyway, or
 *            {@code null} to wait for them indefinitely
 *
 *            <p>
 *            Stand-in, {@code API-GAPS.md} #1.
 */
public record Upgrade(String version, @Nullable Instant deadline) {
}
