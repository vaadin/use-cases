package com.example.uc7;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC7 — Help for one field.
 * <p>
 * In a payment form, F1 or Ctrl+? shows help for the field that has focus, and
 * Escape hides it. The shortcuts belong to the field: each one uses
 * {@code listenOn(field)}, so it only runs while that field has focus, and it
 * does not touch the field's value, cursor or focus.
 * <p>
 * "?" is typed with Shift on common keyboard layouts, and the browser reports
 * it as the key "?" with Shift held. The modifiers of a shortcut must match
 * exactly, so Ctrl+? is registered as {@code Key.of("?")} with {@code CONTROL}
 * and {@code SHIFT}: without {@code SHIFT} it never runs (API-GAPS.md #5).
 */
@Route(value = "uc7", layout = MainLayout.class)
@PageTitle("UC7 — Help for one field")
@UseCaseDescription("Showing help for the focused field with F1 or Ctrl+?")
@Menu(order = 7, title = "UC7 — Help for one field")
public class FieldHelpView extends VerticalLayout {

    private final Div help = new Div();
    private final ShortcutLog log = new ShortcutLog();

    public FieldHelpView() {
        add(new H1("UC7 — Help for one field"));
        add(new Paragraph("Type part of an IBAN, then press F1 or Ctrl+? "
                + "(Ctrl+Shift+/ on a US keyboard) while the cursor is in "
                + "the field. Help for that field appears; Escape hides it. "
                + "Your text, the cursor and the focus stay where they "
                + "were, so you can keep typing. Outside the fields, the "
                + "keys do nothing."));

        TextField iban = new TextField("IBAN");
        TextField reference = new TextField("Payment reference");
        addHelp(iban,
                "An IBAN starts with a two-letter country code and "
                        + "two check digits, e.g. DE89 3704 0044 0532 0130 00. "
                        + "Spaces are optional.");
        addHelp(reference, "Up to 35 characters that the payee sees, "
                + "e.g. an invoice number.");

        help.addClassName("uc-status");
        help.setVisible(false);
        add(new FormLayout(iban, reference), help, log);
    }

    private void addHelp(TextField field, String text) {
        String label = field.getLabel();
        Shortcuts.addShortcutListener(field, () -> show("F1", label, text),
                Key.F1).listenOn(field);
        Shortcuts
                .addShortcutListener(field, () -> show("Ctrl+?", label, text),
                        Key.of("?"), KeyModifier.CONTROL, KeyModifier.SHIFT)
                .listenOn(field);
        Shortcuts.addShortcutListener(field, this::hide, Key.ESCAPE)
                .listenOn(field);
    }

    private void show(String shortcut, String label, String text) {
        help.setText(label + ": " + text);
        help.setVisible(true);
        log.log(shortcut + ": help for " + label);
    }

    private void hide() {
        if (help.isVisible()) {
            help.setVisible(false);
            log.log("Escape: help hidden");
        }
    }
}
