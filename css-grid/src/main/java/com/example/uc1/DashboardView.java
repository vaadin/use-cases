package com.example.uc1;

import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.cssgrid.GridLayout;
import com.example.cssgrid.GridPosition;
import com.example.views.MainLayout;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC1 — Dashboard tiles.
 * <p>
 * A sales dashboard: small KPI tiles, a chart tile that spans several columns
 * and rows, and a table across the full width. The column count follows the
 * available width, and the chart keeps its span. A flex layout can not do this
 * without nesting rows in columns, and then the tiles of different rows no
 * longer line up.
 */
@Route(value = "uc1", layout = MainLayout.class)
@PageTitle("UC1 — Dashboard tiles")
@UseCaseDescription("Tiles of different sizes that line up in rows and columns on a dashboard")
@Menu(order = 1, title = "UC1 — Dashboard tiles")
@StyleSheet("uc1.css")
public class DashboardView extends VerticalLayout {

    /** How many columns and rows the chart tile spans. */
    enum ChartSize {
        SMALL("1 × 1", 1, 1), WIDE("2 × 1", 2, 1), LARGE("2 × 2", 2, 2);

        final String label;
        final int columns;
        final int rows;

        ChartSize(String label, int columns, int rows) {
            this.label = label;
            this.columns = columns;
            this.rows = rows;
        }
    }

    record Order(String customer, String product, String total) {
    }

    private final GridLayout dashboard = new GridLayout();
    private final Div chart = chart();

    public DashboardView() {
        addClassName("uc1-view");
        add(new H1("UC1 — Dashboard tiles"));
        add(new Paragraph("The chart tile spans two columns and two rows, "
                + "and the table spans the full width. Make the window "
                + "narrower: the number of columns changes, and the tiles "
                + "still line up. Change the size of the chart to see the "
                + "other tiles move around it."));

        RadioButtonGroup<ChartSize> chartSize = new RadioButtonGroup<>(
                "Chart size (columns × rows)");
        chartSize.setItems(ChartSize.values());
        chartSize.setItemLabelGenerator(size -> size.label);
        chartSize.setValue(ChartSize.LARGE);

        dashboard.addClassName("uc1-dashboard");
        dashboard.setWidthFull();
        // tag::layout[]
        dashboard
                .setColumns("repeat(auto-fill, minmax(min(100%, 10rem), 1fr))");
        dashboard.setAutoRows("minmax(7rem, auto)");
        dashboard.setGap("1rem");
        dashboard.add(chart);
        dashboard.setPosition(chart, span(ChartSize.LARGE));
        dashboard.add(kpi("Revenue", "€128k", "+4% this week"),
                kpi("Orders", "1,284", "+2% this week"),
                kpi("Returns", "36", "−8% this week"),
                kpi("New customers", "212", "+11% this week"),
                kpi("Average order", "€99", "+1% this week"),
                kpi("Conversion", "3.2%", "+0.3 pt this week"),
                kpi("Visitors", "40k", "−3% this week"),
                kpi("Refunds", "€2.1k", "−5% this week"));
        Component table = table();
        dashboard.add(table);
        // GridPosition has no way to end at the last line (-1).
        table.getElement().getStyle().set("grid-column", "1 / -1");
        chartSize.addValueChangeListener(
                e -> dashboard.setPosition(chart, span(e.getValue())));
        // end::layout[]

        add(chartSize, dashboard);
        add(new BuiltWith("GridLayout", "CSS grid · Java API").point(
                "setColumns(\"repeat(auto-fill, minmax(min(100%, 10rem), 1fr))\") makes as many columns of at least 10rem as fit.")
                .point("A GridPosition with columnSpan(2) and rowSpan(2) lets the chart cover two columns and two rows; the KPI tiles fill the cells around it.")
                .point("setAutoRows(\"minmax(7rem, auto)\") gives every row a height, so a chart that spans two rows is as tall as two tiles.")
                .point("The table spans all columns with grid-column: 1 / -1 through getStyle(), because GridPosition only takes positive lines.")
                .java("uc1/DashboardView", "layout").java("cssgrid/GridLayout")
                .java("cssgrid/GridPosition"));
    }

    private static GridPosition span(ChartSize size) {
        return GridPosition.builder().columnSpan(size.columns)
                .rowSpan(size.rows).build();
    }

    private static Component kpi(String label, String value, String trend) {
        Span labelSpan = new Span(label);
        labelSpan.addClassName("uc1-kpi-label");
        Span valueSpan = new Span(value);
        valueSpan.addClassName("uc1-kpi-value");
        Span trendSpan = new Span(trend);
        trendSpan.addClassName("uc1-kpi-trend");
        Div tile = new Div(labelSpan, valueSpan, trendSpan);
        tile.addClassNames("uc1-tile", "uc1-kpi");
        return tile;
    }

    private static Div chart() {
        Span title = new Span("Revenue per day");
        title.addClassName("uc1-kpi-label");
        Div bars = new Div();
        bars.addClassName("uc1-bars");
        for (int height : List.of(40, 55, 48, 70, 62, 85, 78)) {
            Div bar = new Div();
            bar.addClassName("uc1-bar");
            bar.getStyle().setHeight(height + "%");
            bars.add(bar);
        }
        Div tile = new Div(title, bars);
        tile.addClassNames("uc1-tile", "uc1-chart");
        return tile;
    }

    private static Component table() {
        Grid<Order> orders = new Grid<>();
        orders.addColumn(Order::customer).setHeader("Customer");
        orders.addColumn(Order::product).setHeader("Product");
        orders.addColumn(Order::total).setHeader("Total");
        orders.setItems(new Order("Ana Silva", "Desk lamp", "€89"),
                new Order("Jon Berg", "Office chair", "€349"),
                new Order("Mei Chen", "Monitor arm", "€129"));
        orders.setAllRowsVisible(true);
        orders.addClassName("uc1-tile");
        return orders;
    }

    // Package-private test seams.
    GridLayout dashboard() {
        return dashboard;
    }

    Div chartTile() {
        return chart;
    }
}
