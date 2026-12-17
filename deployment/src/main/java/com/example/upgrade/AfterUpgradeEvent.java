package com.example.upgrade;

import java.util.Map;
import java.util.Optional;

import com.vaadin.flow.component.UI;

/**
 * Tells a UI on the new version that its user has just arrived from the old
 * one.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1 and, for {@code carried}, #4.
 */
public final class AfterUpgradeEvent {

    private final UI ui;
    private final UpgradeType type;
    private final Map<String, String> carried;

    AfterUpgradeEvent(UI ui, UpgradeType type, Map<String, String> carried) {
        this.ui = ui;
        this.type = type;
        this.carried = Map.copyOf(carried);
    }

    /**
     * The UI the user arrived in.
     *
     * @return the UI
     */
    public UI getUI() {
        return ui;
    }

    /**
     * How the user left the old version.
     *
     * @return the type of the move
     */
    public UpgradeType getType() {
        return type;
    }

    /**
     * The value carried under {@code key}, if there is one and it can be read
     * as {@code type}. The value passed through the {@link CarriedStateStore},
     * possibly the user's browser: validate it before use.
     *
     * @param key
     *            the key it was carried under
     * @param type
     *            the type to read it as
     * @param <T>
     *            the type to read it as
     * @return the value, or empty if none was carried or it cannot be read as
     *         {@code type}
     */
    public <T> Optional<T> carried(String key, Class<T> type) {
        return CarriedState.read(carried, key, type);
    }
}
