package com.example;

import java.util.EnumSet;
import java.util.Set;

import tools.jackson.databind.JsonNode;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.dom.DomEventFilter;
import com.vaadin.flow.internal.JacksonUtils;
import com.vaadin.flow.js.JsDefinition;
import com.vaadin.flow.js.JsExpression;
import com.vaadin.flow.js.JsSnippets;
import com.vaadin.flow.server.Command;
import com.vaadin.flow.shared.Registration;

/**
 * Workarounds for keyboard shortcut API that Flow does not have yet. Each
 * method names the {@code API-GAPS.md} entry it stands in for.
 */
public final class MissingAPI {

    private static final OutsideFieldsJs FILTERS = JsSnippets
            .of(OutsideFieldsJs.class);

    private MissingAPI() {
    }

    /**
     * Adds a page-wide shortcut that ignores keys typed into a text input, a
     * text area or an editable element, so that single-key shortcuts such as
     * "N" or "/" do not swallow the characters the user types (API-GAPS.md #4).
     * A matching key press outside such an element runs the command and its
     * browser default is prevented. Keys pressed while an input method editor
     * is composing text are ignored too (API-GAPS.md #7).
     * <p>
     * The modifiers must match exactly, like for
     * {@link com.vaadin.flow.component.Shortcuts#addShortcutListener}. The
     * command runs only while {@code owner} is attached, visible and enabled.
     * <p>
     * Migrate: once {@code ShortcutRegistration} can skip editable targets,
     * replace the call with {@code Shortcuts.addShortcutListener(owner,
     * command, key, modifiers)} plus that option and delete this method.
     *
     * @param owner
     *            the component whose attach state the shortcut follows
     * @param command
     *            the command to run
     * @param key
     *            the key of the shortcut
     * @param modifiers
     *            the modifiers that must be held down
     * @return a registration that removes the shortcut
     */
    public static Registration addShortcutOutsideFields(Component owner,
            Command command, Key key, KeyModifier... modifiers) {
        Set<KeyModifier> held = EnumSet.noneOf(KeyModifier.class);
        held.addAll(Set.of(modifiers));
        DomEventFilter filter = FILTERS.matchOutsideFields(
                JacksonUtils.getMapper().valueToTree(key.getKeys()),
                held.contains(KeyModifier.CONTROL),
                held.contains(KeyModifier.SHIFT),
                held.contains(KeyModifier.ALT),
                held.contains(KeyModifier.META));
        return owner.whenAttached(
                ui -> ui.getElement().addEventListener("keydown", event -> {
                    if (ComponentUtil.isEffectivelyVisible(owner)
                            && owner.getElement().isEnabled()) {
                        command.execute();
                    }
                }).setFilterExpression(filter));
    }

    @JsDefinition
    interface OutsideFieldsJs extends JsSnippets {

        @JsExpression("""
                const [keys, ctrl, shift, alt, meta] = [$0, $1, $2, $3, $4];
                if (event.isComposing || event.ctrlKey !== ctrl
                        || event.shiftKey !== shift || event.altKey !== alt
                        || event.metaKey !== meta) {
                    return false;
                }
                if (!keys.includes(event.key) && !keys.includes(event.code)) {
                    return false;
                }
                const nonText = ['button', 'checkbox', 'color', 'file', 'radio',
                        'range', 'reset', 'submit'];
                const typing = event.composedPath().some((node) =>
                        node.isContentEditable
                        || node.localName === 'textarea'
                        || (node.localName === 'input'
                                && !nonText.includes(node.type)));
                if (typing) {
                    return false;
                }
                event.preventDefault();
                return true;""")
        DomEventFilter matchOutsideFields(JsonNode keys, boolean ctrl,
                boolean shift, boolean alt, boolean meta);
    }
}
