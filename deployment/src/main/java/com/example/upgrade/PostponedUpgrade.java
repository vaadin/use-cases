package com.example.upgrade;

import com.vaadin.flow.function.SerializableRunnable;
import com.vaadin.flow.shared.Registration;

/**
 * An upgrade a decider has postponed, returned by
 * {@link BeforeUpgradeEvent#postpone()}.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1.
 */
public interface PostponedUpgrade {

    /**
     * Moves the UI now, with type {@link UpgradeType#USER}, and the other UIs
     * of its session along with it, with type {@link UpgradeType#FORCED} (see
     * {@link UpgradeRouting}). Does nothing when the UI was already moved, also
     * as another UI's sibling, or this postponement was discarded.
     *
     * @throws IllegalStateException
     *             if called off the UI thread, without the session lock
     */
    void proceed();

    /**
     * Runs when this postponement no longer applies: the UI navigated to
     * another decider, a newer upgrade replaced it, or the upgrade was
     * withdrawn. Does not run when the UI moves. A listener added after the
     * discard never runs.
     *
     * @param listener
     *            run on the UI thread
     * @return a registration that removes the listener
     */
    Registration addDiscardListener(SerializableRunnable listener);
}
