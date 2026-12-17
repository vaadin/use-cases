package com.example.upgrade;

import java.util.Map;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.function.SerializableConsumer;

/**
 * Keeps carried state while the browser reloads.
 *
 * <p>
 * The state is per tab. A server-side store must correlate the old and the new
 * UI of the same tab itself, for example with a key the browser keeps per tab,
 * since a browser moves all its tabs at once.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #4.
 */
public interface CarriedStateStore {

    /**
     * Keeps the state of a UI that is about to move. Called at every move, on
     * the old version, on the UI thread, right before the browser is told to
     * reload; also when the views carried nothing, so a store can drop stale
     * state. The map always holds the engine's own entries under keys starting
     * with {@code vaadin.upgrade.}, such as the type of the move. It may throw:
     * the failure is logged and the move goes on without the state.
     *
     * @param ui
     *            the UI that moves
     * @param state
     *            carried values by key, each as JSON text
     */
    void save(UI ui, Map<String, String> state);

    /**
     * Hands the state saved for this tab to {@code callback} and removes it.
     * Called on the new version. The callback must be called exactly once,
     * synchronously or later, on the UI thread, with an empty map if nothing
     * was saved. Until it is, the UI asks nobody about a pending upgrade but
     * the deadline still moves it; if it never is, the arrival is never
     * announced.
     *
     * @param ui
     *            the UI that arrived
     * @param callback
     *            receives carried values by key, each as JSON text
     */
    void load(UI ui, SerializableConsumer<Map<String, String>> callback);
}
