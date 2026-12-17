package com.example.upgrade;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.function.SerializableSupplier;

/**
 * Turns the {@code carry} suppliers into JSON at the move, and the JSON back
 * into typed values on arrival. Each value becomes its own JSON text under its
 * key, so one that cannot be written or read does not affect the others.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #4.
 */
final class CarriedState {

    /**
     * Keys starting with this are the engine's own; a view cannot carry under
     * them nor read them.
     */
    static final String RESERVED_PREFIX = "vaadin.upgrade.";

    /**
     * The type of the move, saved with the state of every move, since it is per
     * tab.
     */
    static final String TYPE_KEY = RESERVED_PREFIX + "type";

    /**
     * The engine's own mapper: Flow has no public one (see {@code API-GAPS.md}
     * #9).
     */
    static final ObjectMapper MAPPER = JsonMapper.builder().build();

    private static final Logger log = LoggerFactory
            .getLogger(CarriedState.class);

    private CarriedState() {
    }

    /**
     * Reads every supplier, on the UI thread, and writes each value as JSON. A
     * {@code null} value is left out; a supplier that throws or a value that
     * cannot be written is logged and left out, so carrying never stops a move.
     *
     * @param ui
     *            the UI that moves, for the log
     * @param suppliers
     *            the suppliers by key
     * @return the JSON text of each value by key, empty if nothing is carried
     */
    static Map<String, String> write(UI ui,
            Map<String, SerializableSupplier<?>> suppliers) {
        Map<String, String> state = new LinkedHashMap<>();
        suppliers.forEach((key, supplier) -> {
            try {
                Object value = supplier.get();
                if (value != null) {
                    state.put(key, MAPPER.writeValueAsString(value));
                }
            } catch (RuntimeException e) {
                log.warn(
                        "Not carrying {} of UI {}: it could not be read or written as JSON",
                        key, UiUpgrade.describe(ui), e);
            }
        });
        return state;
    }

    /** The type of a move as the JSON text saved under {@link #TYPE_KEY}. */
    static String writeType(UpgradeType type) {
        return MAPPER.writeValueAsString(type);
    }

    /**
     * The type of the move saved with {@code state}, if it is there and a valid
     * type.
     *
     * @param state
     *            the state loaded on arrival, reserved keys included
     * @return the type, or empty
     */
    static Optional<UpgradeType> readType(Map<String, String> state) {
        return read(state, TYPE_KEY, UpgradeType.class);
    }

    /**
     * The state as the views see it, without the engine's reserved keys.
     *
     * @param state
     *            the state loaded on arrival
     * @return a copy without the keys starting with {@link #RESERVED_PREFIX}
     */
    static Map<String, String> withoutReserved(Map<String, String> state) {
        Map<String, String> views = new LinkedHashMap<>(state);
        views.keySet().removeIf(CarriedState::isReserved);
        return views;
    }

    static boolean isReserved(String key) {
        return key.startsWith(RESERVED_PREFIX);
    }

    /**
     * Reads the value carried under {@code key} as {@code type}. Missing,
     * unparsable or of another shape: empty, with a debug line, since the new
     * version may have changed its classes and the text passed through the
     * client.
     *
     * @param state
     *            the JSON text of each value by key
     * @param key
     *            the key the value was carried under
     * @param type
     *            the type to read it as
     * @param <T>
     *            the type to read it as
     * @return the value, or empty
     */
    static <T> Optional<T> read(Map<String, String> state, String key,
            Class<T> type) {
        String json = state.get(key);
        if (json == null) {
            log.debug("Nothing carried under {}", key);
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(MAPPER.readValue(json, type));
        } catch (RuntimeException e) {
            log.debug("Carried {} cannot be read as {}", key, type.getName(),
                    e);
            return Optional.empty();
        }
    }
}
