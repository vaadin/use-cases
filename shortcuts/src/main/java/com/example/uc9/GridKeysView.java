package com.example.uc9;

import java.util.ArrayList;
import java.util.List;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;
import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.ShortcutRegistration;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.editor.Editor;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC9 — Keys in a grid.
 * <p>
 * In a task grid, Delete removes the selected row and F2 edits it in place. In
 * the inline editor, Enter keeps the change and Escape cancels it. The grid's
 * shortcuts use {@code listenOn(grid)}, so they only run while the grid has
 * focus.
 * <p>
 * The inline editor's field is inside the grid, so its key presses also reach
 * the grid's Delete shortcut: Delete in the field would remove the row instead
 * of a character (API-GAPS.md #4). The view therefore removes the grid's Delete
 * and F2 shortcuts while the editor is open and adds them back when it closes.
 */
@Route(value = "uc9", layout = MainLayout.class)
@PageTitle("UC9 — Keys in a grid")
@UseCaseDescription("Deleting and editing grid rows with keys, without breaking the inline editor")
@Menu(order = 9, title = "UC9 — Keys in a grid")
public class GridKeysView extends VerticalLayout {

    /** A row of the grid. */
    public static class Task {
        private String title;

        Task(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }
    }

    private final List<Task> tasks = new ArrayList<>(List.of(
            new Task("Write the release notes"),
            new Task("Review the pull request"),
            new Task("Book the meeting room"), new Task("Update the roadmap")));
    private final Grid<Task> grid = new Grid<>(Task.class, false);
    private final ShortcutLog log = new ShortcutLog();
    private List<ShortcutRegistration> gridShortcuts = List.of();
    private @Nullable String titleBeforeEdit;

    public GridKeysView() {
        add(new H1("UC9 — Keys in a grid"));
        add(new Paragraph("Click a row and press Delete: the row is "
                + "removed. Click a row and press F2: the title opens for "
                + "editing. In the editor, Delete and Backspace edit the "
                + "text, Enter keeps the change and Escape cancels it."));

        Grid.Column<Task> titleColumn = grid.addColumn(Task::getTitle)
                .setHeader("Task");
        grid.setItems(tasks);
        grid.setAllRowsVisible(true);

        Binder<Task> binder = new Binder<>(Task.class);
        Editor<Task> editor = grid.getEditor();
        editor.setBinder(binder);
        TextField titleField = new TextField();
        titleField.setWidthFull();
        binder.forField(titleField).bind(Task::getTitle, Task::setTitle);
        titleColumn.setEditorComponent(titleField);

        Shortcuts
                .addShortcutListener(titleField, editor::closeEditor, Key.ENTER)
                .listenOn(titleField).resetFocusOnActiveElement();
        Shortcuts.addShortcutListener(titleField, () -> {
            // The editor is unbuffered, so the typed title is already in the
            // item: put the old one back before closing.
            Task item = editor.getItem();
            if (item != null && titleBeforeEdit != null) {
                item.setTitle(titleBeforeEdit);
                grid.getDataProvider().refreshItem(item);
            }
            editor.cancel();
        }, Key.ESCAPE).listenOn(titleField);

        editor.addOpenListener(event -> {
            titleBeforeEdit = event.getItem().getTitle();
            gridShortcuts.forEach(ShortcutRegistration::remove);
            gridShortcuts = List.of();
            titleField.focus();
            log.log("F2: editing \"" + titleBeforeEdit + "\"");
        });
        editor.addCloseListener(event -> {
            addGridShortcuts();
            log.log("Editor closed: \"" + event.getItem().getTitle() + "\"");
        });
        editor.addCancelListener(event -> log.log("Escape: edit cancelled"));
        addGridShortcuts();

        add(grid, log);
    }

    private void addGridShortcuts() {
        gridShortcuts = List.of(
                Shortcuts
                        .addShortcutListener(
                                grid, this::deleteSelected, Key.DELETE)
                        .listenOn(grid),
                Shortcuts.addShortcutListener(grid, this::editSelected, Key.F2)
                        .listenOn(grid));
    }

    private void deleteSelected() {
        grid.getSelectedItems().stream().findFirst().ifPresentOrElse(task -> {
            tasks.remove(task);
            grid.deselect(task);
            grid.getDataProvider().refreshAll();
            log.log("Delete: removed \"" + task.getTitle() + "\"");
        }, () -> log.log("Delete: no row selected"));
    }

    private void editSelected() {
        grid.getSelectedItems().stream().findFirst().ifPresentOrElse(
                grid.getEditor()::editItem,
                () -> log.log("F2: no row selected"));
    }
}
