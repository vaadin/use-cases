package com.example.upgrade;

import java.util.LinkedHashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.page.PendingJavaScriptResult;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsInvokers;

/**
 * Keeps carried state in the browser's {@code sessionStorage}, so it needs no
 * infrastructure: one entry per tab, under {@value #KEY}, holding a JSON object
 * of the carried values' JSON texts.
 *
 * <p>
 * {@link #save} queues the write with {@code Page.executeJs}; Flow runs it in
 * the browser before anything queued after it, such as the reload that
 * {@link UpgradeRouting#leave} triggers. A storage that is full or blocked
 * loses the state and leaves a warning in the browser console; the reload still
 * happens. {@link #load} reads and removes the entry in one round trip.
 * Whatever comes back passed through the client: an entry that is not a JSON
 * object of strings is treated as no state at all.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #4.
 */
public final class BrowserCarriedStateStore implements CarriedStateStore {

    static final String KEY = "vaadin.upgrade.carried";

    private static final Logger log = LoggerFactory
            .getLogger(BrowserCarriedStateStore.class);

    /** Creates the store; it holds nothing on the server. */
    public BrowserCarriedStateStore() {
        // Stateless: everything is kept by the browser.
    }

    @Override
    public void save(UI ui, Map<String, String> state) {
        String json = CarriedState.MAPPER.writeValueAsString(state);
        // A full or blocked storage loses the state, never the reload queued
        // after this.
        ui.getPage().executeJs(StorageJs.class).save(KEY, json);
    }

    @Override
    public void load(UI ui,
            SerializableConsumer<Map<String, String>> callback) {
        ui.getPage().executeJs(StorageJs.class).take(KEY)
                .then(value -> callback.accept(parse(value)), error -> {
                    log.warn("Could not load the carried state of UI {}: {}",
                            UiUpgrade.describe(ui), error);
                    callback.accept(Map.of());
                });
    }

    @JsDefinition
    interface StorageJs extends JsInvokers {

        @JsExpression("""
                try {
                    sessionStorage.setItem($0, $1);
                } catch (e) {
                    console.warn('Could not keep the carried state', e);
                }
                """)
        void save(String key, String json);

        @JsExpression("""
                const value = sessionStorage.getItem($0);
                sessionStorage.removeItem($0);
                return value;
                """)
        PendingJavaScriptResult take(String key);
    }

    /**
     * The entry as handed back by the browser: a JSON object of strings in a
     * string, or anything else from a client.
     */
    private static Map<String, String> parse(@Nullable JsonNode value) {
        if (value == null || value.isNull() || value.isMissingNode()) {
            return Map.of();
        }
        if (!value.isString()) {
            log.debug("Ignoring carried state that is not a string: {}",
                    value.getNodeType());
            return Map.of();
        }
        JsonNode entry;
        try {
            entry = CarriedState.MAPPER.readTree(value.asString());
        } catch (RuntimeException e) {
            log.debug("Ignoring carried state that is not JSON", e);
            return Map.of();
        }
        if (!entry.isObject()) {
            log.debug("Ignoring carried state that is not a JSON object: {}",
                    entry.getNodeType());
            return Map.of();
        }
        Map<String, String> state = new LinkedHashMap<>();
        for (var property : entry.properties()) {
            if (!property.getValue().isString()) {
                log.debug("Ignoring carried state whose {} is not a string",
                        property.getKey());
                return Map.of();
            }
            state.put(property.getKey(), property.getValue().asString());
        }
        return state;
    }
}
