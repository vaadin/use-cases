package com.example.uc1;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.example.MissingAPI;
import com.example.common.BuiltWith;
import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC1 — Reorder a list.
 * <p>
 * A task list can be sorted by priority, due date or title. Without a
 * transition the rows jump to their new places and the user loses track of the
 * task they were looking at. The sort listener calls
 * {@link UI#enableViewTransition()}, and every row has its own
 * {@code view-transition-name}, so the browser slides each row from its old
 * position to its new one. Untick "Animate" to compare.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc1", layout = MainLayout.class)
@PageTitle("UC1 — Reorder a list")
@UseCaseDescription("Sliding the rows of a list to their new places when it is sorted")
@Menu(order = 1, title = "UC1 — Reorder a list")
@StyleSheet("uc1.css")
public class SortTasksView extends VerticalLayout {

    /** A task in the list. A lower priority number is more urgent. */
    record Task(int id, String title, int priority, LocalDate due) {
    }

    /** The orders the list can be sorted in. */
    enum SortOrder {
        PRIORITY("Priority", Comparator.comparingInt(Task::priority)),
        DUE_DATE("Due date", Comparator.comparing(Task::due)),
        TITLE("Title", Comparator.comparing(Task::title));

        private final String label;
        private final Comparator<Task> comparator;

        SortOrder(String label, Comparator<Task> comparator) {
            this.label = label;
            this.comparator = comparator;
        }
    }

    static final List<Task> TASKS = List.of(
            new Task(1, "Renew the TLS certificate", 1,
                    LocalDate.of(2026, 3, 14)),
            new Task(2, "Answer the support backlog", 3,
                    LocalDate.of(2026, 3, 10)),
            new Task(3, "Book the team offsite", 4, LocalDate.of(2026, 4, 2)),
            new Task(4, "Fix the login redirect", 2, LocalDate.of(2026, 3, 12)),
            new Task(5, "Draft the release notes", 3,
                    LocalDate.of(2026, 3, 20)),
            new Task(6, "Clean up feature flags", 5,
                    LocalDate.of(2026, 3, 11)));

    private final Div list = new Div();
    private final List<Div> rows = new ArrayList<>();
    private final Checkbox animate = new Checkbox("Animate", true);

    public SortTasksView() {
        add(new H1("UC1 — Reorder a list"));
        add(new Paragraph("Pick another sort order and keep your eyes on one "
                + "task, for example \"Fix the login redirect\": each row "
                + "slides to its new place. Untick \"Animate\" to see the "
                + "rows jump instead. Browsers without the View Transitions "
                + "API, such as Safari 17, always show the jump."));

        RadioButtonGroup<SortOrder> sortBy = new RadioButtonGroup<>("Sort by");
        sortBy.setItems(SortOrder.values());
        sortBy.setItemLabelGenerator(order -> order.label);
        sortBy.setValue(SortOrder.PRIORITY);
        sortBy.addValueChangeListener(e -> {
            if (animate.getValue()) {
                // Only the changes of this response are animated
                UI.getCurrent().enableViewTransition();
            }
            showSorted(e.getValue());
        });

        HorizontalLayout controls = new HorizontalLayout(sortBy, animate);
        controls.setAlignItems(Alignment.END);
        controls.setWrap(true);

        list.addClassName("uc1-list");
        for (Task task : TASKS) {
            Div row = new Div(new Span("P" + task.priority()),
                    new Span(task.title()), new Span(task.due().toString()));
            row.addClassName("uc1-row");
            // tag::name[]
            // The browser pairs the row's old and new position by this name
            MissingAPI.setViewTransitionName(row, "uc1-task-" + task.id());
            // end::name[]
            rows.add(row);
        }
        showSorted(SortOrder.PRIORITY);

        add(controls, list, new BuiltWith(
                "enableViewTransition() + one name per row")
                .point("The sort listener calls UI.enableViewTransition(), so only the response to this click is applied inside document.startViewTransition().")
                .point("Each row has its own view-transition-name. Without names the browser only cross-fades the whole page; with them it moves every row as its own group.")
                .point("The rows are the same components in a new order, not new ones, so the names stay put.")
                .java("uc1/SortTasksView").css("uc1.css"));
    }

    private void showSorted(SortOrder order) {
        list.removeAll();
        sorted(TASKS, order)
                .forEach(task -> list.add(rows.get(TASKS.indexOf(task))));
    }

    static List<Task> sorted(List<Task> tasks, SortOrder order) {
        return tasks.stream().sorted(order.comparator).toList();
    }
}
