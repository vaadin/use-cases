package com.example.uc9;

import java.util.List;
import java.util.stream.IntStream;

import com.example.uc9.GridKeysView.Task;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.textfield.TextField;

import static com.example.ShortcutTestSupport.fireShortcutOn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = GridKeysView.class)
class GridKeysViewTest extends SpringBrowserlessTest {

    @Test
    void deleteRemovesTheSelectedRow() {
        navigate(GridKeysView.class);
        test(grid()).select(1);

        fireShortcutOn(grid(), Key.DELETE);

        assertEquals(List.of("Write the release notes", "Book the meeting room",
                "Update the roadmap"), titles());
        assertTrue(grid().getSelectedItems().isEmpty());
    }

    @Test
    void deleteWhileTheEditorIsOpenDoesNotRemoveTheRow() {
        navigate(GridKeysView.class);
        test(grid()).select(1);
        fireShortcutOn(grid(), Key.F2);
        roundTrip();
        assertTrue(grid().getEditor().isOpen());

        // In the browser, Delete in the editor's field reaches the grid
        fireShortcutOn(grid(), Key.DELETE);

        assertEquals(
                List.of("Write the release notes", "Review the pull request",
                        "Book the meeting room", "Update the roadmap"),
                titles());
    }

    @Test
    void enterKeepsTheEditAndEscapeCancelsIt() {
        navigate(GridKeysView.class);
        test(grid()).select(0);
        fireShortcutOn(grid(), Key.F2);
        roundTrip();
        TextField title = find(TextField.class).single();
        test(title).setValue("Write the blog post");
        fireShortcutOn(title, Key.ENTER);
        assertFalse(grid().getEditor().isOpen());
        assertEquals("Write the blog post", titles().getFirst());

        fireShortcutOn(grid(), Key.F2);
        roundTrip();
        test(title).setValue("Something else");
        fireShortcutOn(title, Key.ESCAPE);
        assertFalse(grid().getEditor().isOpen());
        assertEquals("Write the blog post", titles().getFirst());
    }

    @SuppressWarnings("unchecked")
    private Grid<Task> grid() {
        return find(Grid.class).single();
    }

    private List<String> titles() {
        return IntStream.range(0, test(grid()).size())
                .mapToObj(row -> test(grid()).getRow(row).getTitle()).toList();
    }
}
