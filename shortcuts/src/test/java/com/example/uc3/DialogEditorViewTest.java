package com.example.uc3;

import java.util.List;
import java.util.stream.IntStream;

import com.example.uc3.DialogEditorView.Task;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * That the view's shortcuts stay quiet while the dialog is open is decided in
 * the browser, by the shortcut filter's check of where the key press came from.
 * The browserless test can not simulate a key press from inside the dialog
 * (API-GAPS.md #10), so it was checked in a browser.
 */
@SpringBootTest
@ViewPackages(classes = DialogEditorView.class)
class DialogEditorViewTest extends SpringBrowserlessTest {

    @Test
    void deleteRemovesTheSelectedTask() {
        navigate(DialogEditorView.class);

        fireShortcut(Key.DELETE);

        assertEquals(
                List.of("Review the pull request", "Book the meeting room"),
                titles());
    }

    @Test
    void enterInTheDialogSavesAndClosesIt() {
        navigate(DialogEditorView.class);
        test(find(Button.class).withText("Edit").single()).click();
        test(find(TextField.class).single()).setValue("Write the blog post");

        fireShortcut(Key.ENTER);

        assertEquals("Write the blog post", titles().getFirst());
        assertTrue(find(Dialog.class).all().isEmpty());
    }

    @SuppressWarnings("unchecked")
    private List<String> titles() {
        Grid<Task> grid = find(Grid.class).single();
        return IntStream.range(0, test(grid).size())
                .mapToObj(row -> test(grid).getRow(row).title()).toList();
    }
}
