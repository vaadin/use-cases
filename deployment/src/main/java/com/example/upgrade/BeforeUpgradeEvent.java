package com.example.upgrade;

import java.util.LinkedHashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.function.SerializableSupplier;

/**
 * Asks the deciders of one UI whether it can move to a newer version now. One
 * event is shared by all the deciders asked at the same time: if any of them
 * postpones, the UI stays.
 *
 * <p>
 * Stand-in, {@code API-GAPS.md} #1 and, for {@code carry}, #4.
 */
public final class BeforeUpgradeEvent {

    private static final Logger log = LoggerFactory
            .getLogger(BeforeUpgradeEvent.class);

    private final UI ui;
    private final Upgrade upgrade;
    private final PostponedUpgrade postponement;
    private final Map<String, SerializableSupplier<?>> carried = new LinkedHashMap<>();
    private boolean postponed;

    BeforeUpgradeEvent(UI ui, Upgrade upgrade, PostponedUpgrade postponement) {
        this.ui = ui;
        this.upgrade = upgrade;
        this.postponement = postponement;
    }

    /**
     * The UI that would move.
     *
     * @return the UI
     */
    public UI getUI() {
        return ui;
    }

    /**
     * The upgrade the UI would move to.
     *
     * @return the upgrade
     */
    public Upgrade getUpgrade() {
        return upgrade;
    }

    /**
     * Keeps this UI on the old version until {@link PostponedUpgrade#proceed()}
     * or the deadline. Postponing delays the move; it cannot prevent it once
     * the upgrade has a deadline. It holds only until this or another UI of the
     * same session moves, or the deadline: the UIs of a session move together
     * (see {@link UpgradeRouting}).
     *
     * @return the postponement, the same one for every decider asked with this
     *         event
     */
    public PostponedUpgrade postpone() {
        postponed = true;
        return postponement;
    }

    /**
     * Registers state to take along to the new version. The supplier is read
     * right before the move, whatever its type, so it sees what the user typed
     * after this call. It runs on the thread that performs the move, with the
     * session locked, and must be quick and non-blocking. A {@code null} result
     * is not carried; a later registration under the same key replaces this
     * one. May be called whether or not the decider postpones. Keys starting
     * with {@code vaadin.upgrade.} are reserved: a value carried under one is
     * ignored, with a warning.
     *
     * <p>
     * Values are written as JSON: strings, numbers, booleans, records and lists
     * or maps of those.
     *
     * <p>
     * <strong>Security:</strong> depending on the {@link CarriedStateStore},
     * the state may pass through the user's browser. Treat it like any other
     * input from the client: validate it on arrival, and never carry secrets or
     * anything that grants access.
     *
     * @param key
     *            identifies the value on arrival
     * @param value
     *            read right before the move
     * @param <T>
     *            the type of the value
     */
    public <T> void carry(String key, SerializableSupplier<@Nullable T> value) {
        if (CarriedState.isReserved(key)) {
            log.warn(
                    "Not carrying {} of UI {}: keys starting with {} are reserved",
                    key, UiUpgrade.describe(ui), CarriedState.RESERVED_PREFIX);
            return;
        }
        carried.put(key, value);
    }

    boolean isPostponed() {
        return postponed;
    }

    /**
     * Undoes the postponement of a decider that then failed, back to
     * {@code value} from before it was asked.
     */
    void restorePostponed(boolean value) {
        postponed = value;
    }

    Map<String, SerializableSupplier<?>> carried() {
        return carried;
    }
}
