package com.example;

import com.vaadin.browserless.internal.Shortcuts;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;

/**
 * Fires a shortcut on a given component, for shortcuts that use
 * {@code listenOn(component)}. The public {@code fireShortcut} of a browserless
 * test only dispatches the key press on the UI or the open modal, and the
 * browserless test has no public way to dispatch it on a field or panel
 * (API-GAPS.md #10).
 * <p>
 * Migrate: once the browserless test can fire a shortcut on a component, use
 * that and delete this class.
 */
public final class ShortcutTestSupport {

    private ShortcutTestSupport() {
    }

    /**
     * Presses the key with the modifiers while the focus is inside the given
     * component, so that the shortcuts listening on it run.
     *
     * @param listenOn
     *            the component that gets the key press
     * @param key
     *            the key
     * @param modifiers
     *            the modifiers held down
     */
    public static void fireShortcutOn(Component listenOn, Key key,
            KeyModifier... modifiers) {
        Shortcuts._fireShortcut(listenOn, key, modifiers);
    }
}
