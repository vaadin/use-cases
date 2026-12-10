package com.example.uc1;

import java.util.List;

import com.example.uc1.SortTasksView.SortOrder;
import com.example.uc1.SortTasksView.Task;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.BrowserlessTestConfig;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@BrowserlessTestConfig(featureFlags = "viewTransitions")
@ViewPackages(classes = SortTasksView.class)
class SortTasksViewTest extends SpringBrowserlessTest {

    @Test
    void sortingReordersTheRowsInsideATransition() {
        navigate(SortTasksView.class);
        assertEquals("UC1 — Reorder a list",
                findInView(H1.class).single().getText());
        assertEquals("Renew the TLS certificate", titles().getFirst());
        takeTransitionRequest();

        selectSortOrder("Due date");

        assertEquals(
                List.of("Answer the support backlog", "Clean up feature flags",
                        "Fix the login redirect", "Renew the TLS certificate",
                        "Draft the release notes", "Book the team offsite"),
                titles());
        assertTrue(takeTransitionRequest());
    }

    @Test
    void untickingAnimateSortsWithoutATransition() {
        navigate(SortTasksView.class);
        test(find(Checkbox.class).withCaption("Animate").single()).click();
        takeTransitionRequest();

        selectSortOrder("Title");

        assertEquals(
                List.of("Answer the support backlog", "Book the team offsite",
                        "Clean up feature flags", "Draft the release notes",
                        "Fix the login redirect", "Renew the TLS certificate"),
                titles());
        assertFalse(takeTransitionRequest());
    }

    @Test
    void everyRowHasItsOwnTransitionName() {
        navigate(SortTasksView.class);

        List<String> names = rows().stream()
                .map(row -> row.getStyle().get("view-transition-name"))
                .distinct().toList();

        assertEquals(SortTasksView.TASKS.size(), names.size());
        assertTrue(names.contains("uc1-task-4"));
    }

    @Test
    void sortedOrdersByTheChosenField() {
        assertEquals(List.of(1, 4, 2, 5, 3, 6),
                SortTasksView.sorted(SortTasksView.TASKS, SortOrder.PRIORITY)
                        .stream().map(Task::id).toList());
    }

    @SuppressWarnings("unchecked")
    private void selectSortOrder(String label) {
        test(find(RadioButtonGroup.class).single()).selectItem(label);
    }

    private List<Div> rows() {
        return find(Div.class).withClassName("uc1-row").all();
    }

    private List<String> titles() {
        return rows().stream().map(row -> ((Span) row.getChildren().skip(1)
                .findFirst().orElseThrow()).getText()).toList();
    }
}
