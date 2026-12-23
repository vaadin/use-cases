package com.example.uc4;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC4 — Undo, not in fields.
 * <p>
 * Ctrl+Z (Cmd+Z on a Mac) undoes the last change on a tag board. The page also
 * has a text field, where Ctrl+Z must keep undoing typing, as the browser does.
 * <p>
 * Registered page-wide, the shortcut also runs when the focus is in the text
 * field: it undoes a tag and prevents the browser's text undo.
 * {@code ShortcutRegistration} has no option to skip key presses typed into a
 * field (API-GAPS.md #4). The view therefore offers the workaround Flow has:
 * {@code listenOn(board)} limits the shortcut to key presses inside the board,
 * which the board gets as long as it or one of its buttons has focus. The
 * reader has to click the board before Ctrl+Z works.
 */
@Route(value = "uc4", layout = MainLayout.class)
@PageTitle("UC4 — Undo, not in fields")
@UseCaseDescription("Undoing view changes with Ctrl+Z while fields keep their own undo")
@Menu(order = 4, title = "UC4 — Undo, not in fields")
@StyleSheet("uc4.css")
public class UndoView extends VerticalLayout {

    enum Scope {
        PAGE("The whole page"), BOARD("The tag board only");

        private final String label;

        Scope(String label) {
            this.label = label;
        }
    }

    private final Div board = new Div();
    private final Div tags = new Div();
    private final Deque<Span> added = new ArrayDeque<>();
    private final ShortcutLog log = new ShortcutLog();
    private List<ShortcutRegistration> undoShortcuts = List.of();

    public UndoView() {
        addClassName("uc4-view");
        add(new H1("UC4 — Undo, not in fields"));
        add(new Paragraph("Add a few tags, then press Ctrl+Z (Cmd+Z on a "
                + "Mac) to undo the last one. Now type in the board title "
                + "and press Ctrl+Z there. With \"The whole page\", the "
                + "shortcut removes a tag and the text is not undone. With "
                + "\"The tag board only\", Ctrl+Z in the title undoes the "
                + "typing, but the board needs focus for its own undo: "
                + "click it first."));

        TextField title = new TextField("Board title");
        title.setValue("Sprint 42");

        tags.addClassName("uc4-tags");
        board.addClassName("uc4-board");
        board.getElement().setAttribute("tabindex", "0");
        board.add(new Button("Add red", event -> addTag("red")),
                new Button("Add green", event -> addTag("green")),
                new Button("Add blue", event -> addTag("blue")), tags);

        RadioButtonGroup<Scope> scope = new RadioButtonGroup<>(
                "Ctrl+Z listens on");
        scope.setItems(Scope.values());
        scope.setItemLabelGenerator(item -> item.label);
        scope.addValueChangeListener(event -> listenOn(event.getValue()));
        scope.setValue(Scope.PAGE);

        add(title, scope, board, log);
    }

    private void listenOn(Scope scope) {
        undoShortcuts.forEach(ShortcutRegistration::remove);
        undoShortcuts = List.of(
                Shortcuts.addShortcutListener(this, () -> undo("Ctrl+Z"),
                        Key.KEY_Z, KeyModifier.CONTROL),
                Shortcuts.addShortcutListener(this, () -> undo("Cmd+Z"),
                        Key.KEY_Z, KeyModifier.META));
        if (scope == Scope.BOARD) {
            undoShortcuts.forEach(shortcut -> shortcut.listenOn(board));
        }
    }

    private void addTag(String color) {
        Span tag = new Span(color);
        tag.addClassNames("uc4-tag", "uc4-" + color);
        tags.add(tag);
        added.push(tag);
    }

    private void undo(String shortcut) {
        Span tag = added.poll();
        if (tag == null) {
            log.log(shortcut + ": nothing to undo");
            return;
        }
        tags.remove(tag);
        log.log(shortcut + ": removed the " + tag.getText() + " tag");
    }
}
