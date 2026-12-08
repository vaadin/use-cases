package com.example.uc7;

import java.util.List;

import com.example.MissingAPI;
import com.example.common.BuiltWith;
import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC7 — Sort a Grid.
 * <p>
 * The same wish as UC1, sorting with rows that slide to their new places, but
 * for a {@link Grid}. It does not work: Grid renders its rows in the browser
 * and reuses the same row elements for different items while scrolling, so
 * there is no server-side component per row to give a
 * {@code view-transition-name} ({@code API-GAPS.md} #7). The best the view can
 * do is to ask for a transition in the sort listener and name the Grid as a
 * whole: the Grid cross-fades from the old order to the new one while the rest
 * of the page stays still.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc7", layout = MainLayout.class)
@PageTitle("UC7 — Sort a Grid")
@UseCaseDescription("Animating the rows of a Grid when it is sorted, and why it only cross-fades")
@Menu(order = 7, title = "UC7 — Sort a Grid")
public class SortGridView extends VerticalLayout {

    record Employee(String name, String team, int startYear) {
    }

    static final List<Employee> EMPLOYEES = List.of(
            new Employee("Aino Virtanen", "Platform", 2019),
            new Employee("Ben Okafor", "Design", 2022),
            new Employee("Carla Ruiz", "Sales", 2017),
            new Employee("Dmitri Sokolov", "Platform", 2021),
            new Employee("Emma Lindqvist", "Support", 2020),
            new Employee("Farid Haddad", "Design", 2018),
            new Employee("Grace Chen", "Sales", 2023),
            new Employee("Hugo Martin", "Support", 2016));

    final Grid<Employee> grid = new Grid<>();

    public SortGridView() {
        add(new H1("UC7 — Sort a Grid"));
        add(new Paragraph("Click a column header to sort. Unlike the list "
                + "in UC1, the rows do not slide to their new places: the "
                + "whole grid cross-fades from the old order to the new "
                + "one. This is a gap in the API, not a setting."));

        grid.addColumn(Employee::name).setHeader("Name").setSortable(true)
                .setComparator(Employee::name);
        grid.addColumn(Employee::team).setHeader("Team").setSortable(true)
                .setComparator(Employee::team);
        grid.addColumn(Employee::startYear).setHeader("Started")
                .setSortable(true).setComparator(Employee::startYear);
        grid.setItems(EMPLOYEES);
        grid.setAllRowsVisible(true);
        grid.setWidth("min(100%, 40rem)");
        // tag::sort[]
        // The grid is one group: it cross-fades, the rest of the page stays
        MissingAPI.setViewTransitionName(grid, "uc7-grid");
        grid.addSortListener(e -> UI.getCurrent().enableViewTransition());
        // end::sort[]

        add(grid, new BuiltWith("enableViewTransition() in a sort listener")
                .point("The sort listener calls UI.enableViewTransition(). The rows in the new order arrive in the same response, so they are applied inside the transition.")
                .point("The Grid has one view-transition-name, so it cross-fades as a whole instead of being part of the page-wide snapshot.")
                .point("A row can not get its own name: Grid renders rows in the browser and reuses row elements for other items (API-GAPS.md #7).")
                .java("uc7/SortGridView", "sort"));
    }
}
