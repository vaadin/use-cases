package com.example.uc2;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.data.validator.EmailValidator;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC2 — Save a form.
 * <p>
 * A contact form saves with Ctrl+S (Cmd+S on a Mac), the same as a click on its
 * Save button: {@link ClickNotifier#addClickShortcut} turns the shortcut into a
 * click. The button is enabled only while the form has unsaved changes, and a
 * disabled button ignores its shortcut, so Ctrl+S on an unchanged form does
 * nothing.
 * <p>
 * Two options of the registration are needed to make it work, and neither is
 * the default for a click shortcut: {@code resetFocusOnActiveElement()} so that
 * the field being edited sends its value first (API-GAPS.md #2), and
 * {@code setBrowserDefaultAllowed(false)}, because a click shortcut lets the
 * browser's own Ctrl+S, "Save Page", run too (API-GAPS.md #3).
 */
@Route(value = "uc2", layout = MainLayout.class)
@PageTitle("UC2 — Save a form")
@UseCaseDescription("Saving a form with Ctrl+S, only when it has unsaved changes")
@Menu(order = 2, title = "UC2 — Save a form")
public class SaveFormView extends VerticalLayout {

    private final Binder<Contact> binder = new Binder<>(Contact.class);
    private final Contact saved = new Contact();
    private final Span savedStatus = new Span("Nothing saved yet.");
    private final ShortcutLog log = new ShortcutLog();

    public SaveFormView() {
        add(new H1("UC2 — Save a form"));
        add(new Paragraph("Press Ctrl+S (Cmd+S on a Mac) now: nothing "
                + "happens, because the form has no changes and Save is "
                + "disabled. Type a name and an email and press Ctrl+S "
                + "while the cursor is still in the field. The form saves "
                + "what you typed, and Save is disabled again until the "
                + "next change. An invalid email is not saved."));

        TextField name = new TextField("Name");
        EmailField email = new EmailField("Email");
        binder.forField(name).asRequired("Enter a name").bind(Contact::getName,
                Contact::setName);
        binder.forField(email).asRequired("Enter an email")
                .withValidator(new EmailValidator("Enter a valid email"))
                .bind(Contact::getEmail, Contact::setEmail);
        binder.readBean(saved);

        Button save = new Button("Save", event -> save());
        save.addThemeVariants(ButtonVariant.PRIMARY);
        save.setEnabled(false);
        for (KeyModifier modifier : new KeyModifier[] { KeyModifier.CONTROL,
                KeyModifier.META }) {
            ShortcutRegistration shortcut = save
                    .addClickShortcut(Key.KEY_S, modifier)
                    .resetFocusOnActiveElement();
            shortcut.setBrowserDefaultAllowed(false);
        }
        binder.addStatusChangeListener(
                event -> save.setEnabled(binder.hasChanges()));

        savedStatus.addClassName("uc-status");
        add(new FormLayout(name, email), save, savedStatus, log);
    }

    private void save() {
        if (binder.writeBeanIfValid(saved)) {
            binder.readBean(saved);
            savedStatus.setText("Saved: " + saved.getName() + " <"
                    + saved.getEmail() + ">");
            log.log("Saved " + saved.getName());
        } else {
            log.log("Not saved: the form has errors");
        }
    }
}
