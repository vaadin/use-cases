package com.example.uc1;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC1 — Save while typing.
 * <p>
 * The user writes a draft in a text area and presses Ctrl+S (Cmd+S on a Mac) to
 * save it without leaving the field. The shortcut is page-wide:
 * {@link Shortcuts#addShortcutListener} listens on the UI, so it works wherever
 * the focus is, and it prevents the browser's "Save Page" dialog.
 * <p>
 * A text area sends its value to the server only when it loses focus, so the
 * key press reaches the server before the text the user just typed.
 * {@link ShortcutRegistration#resetFocusOnActiveElement()} blurs and refocuses
 * the field first, which sends the value. The checkbox turns that off to show
 * what is saved without it (API-GAPS.md #2). Ctrl and Cmd need one registration
 * each (API-GAPS.md #1).
 */
@Route(value = "uc1", layout = MainLayout.class)
@PageTitle("UC1 — Save while typing")
@UseCaseDescription("Saving the text being edited with Ctrl+S, without leaving the field")
@Menu(order = 1, title = "UC1 — Save while typing")
@StyleSheet("uc1.css")
public class SaveDraftView extends VerticalLayout {

    private static final DateTimeFormatter TIME = DateTimeFormatter
            .ofPattern("HH:mm:ss");

    private final TextArea draft = new TextArea("Draft");
    private final Span savedStatus = new Span("Not saved yet.");
    private final Pre savedText = new Pre();
    private final ShortcutLog log = new ShortcutLog();

    public SaveDraftView() {
        addClassName("uc1-view");
        add(new H1("UC1 — Save while typing"));
        add(new Paragraph("Type in the draft and press Ctrl+S (Cmd+S on a "
                + "Mac) without leaving the field. The server saves the "
                + "draft and shows below what it got. The browser's \"Save "
                + "Page\" dialog does not open, and you can keep typing."));
        add(new Paragraph("Clear the checkbox, type a few more words and "
                + "press Ctrl+S again: the server now saves the text as it "
                + "was before your last edit, because the field has not "
                + "sent its value yet."));

        draft.addClassName("uc1-draft");
        draft.setValue("Meeting notes:\n- ");
        draft.setWidthFull();

        List<ShortcutRegistration> saveShortcuts = List.of(
                Shortcuts
                        .addShortcutListener(this, () -> save("Ctrl+S"),
                                Key.KEY_S, KeyModifier.CONTROL)
                        .resetFocusOnActiveElement(),
                Shortcuts
                        .addShortcutListener(this, () -> save("Cmd+S"),
                                Key.KEY_S, KeyModifier.META)
                        .resetFocusOnActiveElement());

        Checkbox sendLatest = new Checkbox("Send the latest text before saving",
                true);
        sendLatest.setHelperText(
                "ShortcutRegistration" + ".resetFocusOnActiveElement()");
        sendLatest.addValueChangeListener(
                event -> saveShortcuts.forEach(shortcut -> shortcut
                        .setResetFocusOnActiveElement(event.getValue())));

        savedStatus.addClassName("uc1-status");
        savedText.addClassName("uc1-saved");
        savedText.setVisible(false);

        add(draft, sendLatest, savedStatus, savedText, log);
    }

    private void save(String shortcut) {
        String text = draft.getValue();
        savedStatus.setText("Saved " + text.length() + " characters at "
                + LocalTime.now().format(TIME) + ":");
        savedText.setText(text);
        savedText.setVisible(true);
        log.log(shortcut + ": saved " + text.length() + " characters");
    }
}
