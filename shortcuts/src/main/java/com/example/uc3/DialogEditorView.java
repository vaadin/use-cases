package com.example.uc3;

import java.util.ArrayList;
import java.util.List;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import com.example.views.ShortcutLog;

import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.Shortcuts;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC3 — Edit in a dialog.
 * <p>
 * The view has page-wide shortcuts: Delete removes the selected task and Ctrl+S
 * saves the list. The edit dialog has its own: Enter saves the dialog, Escape
 * closes it. While the modal dialog is open, the view's shortcuts must not run:
 * Delete in the dialog's text field deletes a character, not the task.
 * <p>
 * A dialog's default modality, {@code ModalityMode.VISUAL}, does not block
 * requests from the components behind it, so the server would run the view's
 * shortcuts. What keeps them quiet is the shortcut's filter in the browser: it
 * ignores a key press that comes from an overlay the shortcut's owner is not
 * in. It ignores it completely, so it does not prevent the browser's default
 * either: Ctrl+S in the dialog opens the browser's "Save Page" dialog
 * (API-GAPS.md #9). The dialog's Enter shortcut is an {@code addClickShortcut}
 * on its Save button.
 */
@Route(value = "uc3", layout = MainLayout.class)
@PageTitle("UC3 — Edit in a dialog")
@UseCaseDescription("Keeping the view's shortcuts quiet while a dialog has its own")
@Menu(order = 3, title = "UC3 — Edit in a dialog")
public class DialogEditorView extends VerticalLayout {

    /** A task in the list. */
    public record Task(int id, String title) {
    }

    private final List<Task> tasks = new ArrayList<>(
            List.of(new Task(1, "Write the release notes"),
                    new Task(2, "Review the pull request"),
                    new Task(3, "Book the meeting room")));
    private final Grid<Task> grid = new Grid<>();
    private final ShortcutLog log = new ShortcutLog();
    private int nextId = 4;

    public DialogEditorView() {
        add(new H1("UC3 — Edit in a dialog"));
        add(new Paragraph("Select a task. Delete removes it, Ctrl+S (Cmd+S "
                + "on a Mac) saves the list. Click Edit: in the dialog, "
                + "Enter saves and Escape closes it. Press Delete in the "
                + "dialog's field: it deletes a character, not the task. "
                + "Press Ctrl+S there: the list is not saved, but the "
                + "browser's own \"Save Page\" dialog opens, because "
                + "nothing stops it while the dialog is open."));

        grid.addColumn(Task::title).setHeader("Task");
        grid.setItems(tasks);
        grid.setAllRowsVisible(true);
        grid.select(tasks.getFirst());

        Shortcuts.addShortcutListener(this, this::deleteSelected, Key.DELETE);
        Shortcuts.addShortcutListener(this, () -> saveList("Ctrl+S"), Key.KEY_S,
                KeyModifier.CONTROL);
        Shortcuts.addShortcutListener(this, () -> saveList("Cmd+S"), Key.KEY_S,
                KeyModifier.META);

        Button edit = new Button("Edit", event -> openEditor());
        Button add = new Button("Add", event -> {
            Task task = new Task(nextId++, "New task");
            tasks.add(task);
            grid.getDataProvider().refreshAll();
            grid.select(task);
        });

        add(grid, new HorizontalLayout(edit, add), log);
    }

    private void deleteSelected() {
        grid.getSelectedItems().stream().findFirst().ifPresentOrElse(task -> {
            tasks.remove(task);
            grid.deselect(task);
            grid.getDataProvider().refreshAll();
            log.log("Delete: removed \"" + task.title() + "\"");
        }, () -> log.log("Delete: no task selected"));
    }

    private void saveList(String shortcut) {
        log.log(shortcut + ": saved " + tasks.size() + " tasks");
    }

    private void openEditor() {
        Task task = grid.getSelectedItems().stream().findFirst().orElse(null);
        if (task == null) {
            log.log("Edit: no task selected");
            return;
        }
        Dialog dialog = new Dialog("Edit task");
        TextField title = new TextField("Title");
        title.setValue(task.title());
        title.setWidthFull();
        Button save = new Button("Save", event -> {
            Task edited = new Task(task.id(), title.getValue());
            tasks.set(tasks.indexOf(task), edited);
            grid.getDataProvider().refreshAll();
            grid.select(edited);
            log.log("Dialog: saved \"" + edited.title() + "\"");
            dialog.close();
        });
        save.addThemeVariants(ButtonVariant.PRIMARY);
        save.addClickShortcut(Key.ENTER);
        Button cancel = new Button("Cancel", event -> dialog.close());
        dialog.add(title);
        dialog.getFooter().add(cancel, save);
        dialog.open();
        title.focus();
    }
}
