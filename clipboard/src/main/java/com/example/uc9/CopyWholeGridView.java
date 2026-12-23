package com.example.uc9;

import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.clipboard.Clipboard;
import com.vaadin.flow.component.clipboard.ClipboardContent;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.grid.ColumnTextAlign;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.FlexLayout;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.renderer.LocalDateRenderer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.function.SerializableFunction;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC9 — Copy the whole grid.
 * <p>
 * The opposite of UC5: the user filters, sorts, reorders and hides columns of
 * an orders grid, clicks Copy table, and pastes into a spreadsheet, a document
 * or an email with the rows and columns intact. The copy holds an HTML table
 * and tab-separated text, the formats UC5 reads, with the visible columns in
 * their current order, their header texts, and every matching row in the
 * current sort order — not only the rows the grid has loaded. A second button
 * copies only the selected rows.
 * <p>
 * The clipboard write has to run in the browser's click handler, so the content
 * must be in the browser before the click. {@code ClipboardContent.html} only
 * takes a literal, and calling {@code Clipboard.onClick} again on the same
 * button adds a second binding instead of replacing the first. So the view
 * builds a new copy button, with the content bound as literals, each time the
 * filter, the sort order, the columns or the selection change, and swaps it in
 * for the old one. Every change therefore sends the whole table to the browser,
 * whether the user copies or not; that is why the copy stops at
 * {@value #MAX_ROWS} rows. See {@code clipboard/API-GAPS.md} #2.
 * <p>
 * The rows come from the backend with the grid's filter and sort order, not
 * from the grid, which only holds the rows it renders. A cell's text comes from
 * a text function declared with each column, because a {@code Grid.Column} can
 * not say what text its renderer shows — the same finding as
 * {@code grid-export/API-GAPS.md} #1 and #5, and the same fix as its
 * {@code withColumnExtractor}. The column order comes from the grid's
 * {@code ColumnReorderEvent}, because {@code Grid#getColumns()} does not follow
 * a drag reorder ({@code grid-export/API-GAPS.md} #7).
 * <p>
 * Ctrl/Cmd+C on the grid does not copy rows: the clipboard API binds a write to
 * a click only, and a server-side shortcut listener runs after the user gesture
 * is gone. See {@code clipboard/API-GAPS.md} #7.
 */
@Route(value = "uc9", layout = MainLayout.class)
@PageTitle("UC9 — Copy the whole grid")
@UseCaseDescription("Copying a filtered, sorted grid as a table for a spreadsheet")
@Menu(order = 9, title = "UC9 — Copy the whole grid")
@StyleSheet("uc9.css")
public class CopyWholeGridView extends VerticalLayout {

    /**
     * The most rows a copy holds. The whole table is sent to the browser on
     * every change, before any click, so it has to stay small enough for that.
     */
    static final int MAX_ROWS = 1000;

    private static final DateTimeFormatter DATE = DateTimeFormatter
            .ofPattern("yyyy-MM-dd");

    final Grid<Order> grid = new Grid<>();

    final TextField filter = new TextField();

    final Span summary = new Span();

    /**
     * The copy of the whole grid, or {@code null} while it can not be copied.
     */
    @Nullable
    CopyTable allRows;

    /** The copy of the selected rows, or {@code null} while there is none. */
    @Nullable
    CopyTable selectedRows;

    Button copyAll = new Button();

    Button copySelected = new Button();

    private final HorizontalLayout actions = new HorizontalLayout(copyAll,
            copySelected, summary);

    /**
     * The text of each column's cells. An identity map, because
     * {@code Grid.Column} does not override {@code equals}.
     */
    private final Map<Grid.Column<Order>, SerializableFunction<Order, String>> cellText = new IdentityHashMap<>();

    private List<Grid.Column<Order>> columnOrder = List.of();

    public CopyWholeGridView() {
        setSizeFull();
        add(new H1("UC9 — Copy the whole grid"));
        add(new Paragraph("Filter and sort the orders, drag a column to "
                + "another place or hide one, then click Copy table and "
                + "paste into Excel, Google Sheets, a document or an email. "
                + "The paste has the columns you see, in the same order, the "
                + "headers, and every matching row in the current sort order "
                + "— not only the rows on screen. Select rows to copy only "
                + "those."));
        add(new Paragraph("A copy holds at most "
                + String.format(Locale.US, "%,d", MAX_ROWS) + " rows. The "
                + "browser only lets the page write to the clipboard while "
                + "it handles the click, so the table has to be in the "
                + "browser before you click: it is sent again each time "
                + "the filter, the sort order, the columns or the selection "
                + "change. When more orders match, Copy table is disabled "
                + "until the filter narrows them down, and the same limit "
                + "applies to the selected rows. Ctrl+C / Cmd+C on the "
                + "grid does not copy rows."));

        configureGrid();

        filter.setPlaceholder("Filter by customer, product or status");
        filter.setClearButtonVisible(true);
        filter.setPrefixComponent(VaadinIcon.SEARCH.create());
        filter.setValueChangeMode(ValueChangeMode.LAZY);
        filter.setWidth("min(100%, 22em)");
        filter.addValueChangeListener(event -> {
            grid.getDataProvider().refreshAll();
            updateCopies();
        });

        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        actions.setWrap(true);

        add(filter, columnToggles(), actions, grid);
        updateCopies();
    }

    private void configureGrid() {
        grid.setSizeFull();
        // Below the controls on a phone, the grid would shrink to a sliver.
        grid.setMinHeight("20em");
        grid.setSelectionMode(Grid.SelectionMode.MULTI);
        grid.setColumnReorderingAllowed(true);
        grid.setMultiSort(true);

        addColumn(grid.addColumn(Order::number), "Order", "number",
                order -> Integer.toString(order.number()));
        addColumn(grid.addColumn(Order::customer), "Customer", "customer",
                Order::customer);
        addColumn(grid.addColumn(Order::product), "Product", "product",
                Order::product);
        addColumn(grid.addColumn(Order::quantity), "Qty", "quantity",
                order -> Integer.toString(order.quantity()))
                .setTextAlign(ColumnTextAlign.END);
        addColumn(grid.addColumn(CopyWholeGridView::formatTotal), "Total",
                "total", CopyWholeGridView::formatTotal)
                .setTextAlign(ColumnTextAlign.END);
        addColumn(
                grid.addColumn(
                        new ComponentRenderer<>(CopyWholeGridView::statusCell)),
                "Status", "status", order -> order.status().label());
        addColumn(
                grid.addColumn(
                        new LocalDateRenderer<>(Order::ordered, () -> DATE)),
                "Ordered", "ordered", order -> DATE.format(order.ordered()));
        columnOrder = grid.getColumns();

        grid.setItems(
                query -> Orders.fetch(filter.getValue(), query.getSortOrders(),
                        query.getOffset(), query.getLimit()),
                query -> Orders.count(filter.getValue()));

        grid.addSortListener(event -> updateCopies());
        grid.addColumnReorderListener(event -> {
            columnOrder = event.getColumns();
            updateCopies();
        });
        grid.addSelectionListener(event -> updateSelectedCopy());
    }

    /**
     * Adds a sortable column with the text its cells copy as. For a rendered
     * column the text is what the renderer shows, written once more, because
     * the column can not tell.
     */
    private Grid.Column<Order> addColumn(Grid.Column<Order> column,
            String header, String sortProperty,
            SerializableFunction<Order, String> text) {
        column.setHeader(header).setKey(sortProperty)
                .setSortProperty(sortProperty).setAutoWidth(true);
        cellText.put(column, text);
        return column;
    }

    private Component columnToggles() {
        FlexLayout toggles = new FlexLayout(new Span("Columns:"));
        toggles.addClassName("uc9-column-toggles");
        for (Grid.Column<Order> column : grid.getColumns()) {
            Checkbox toggle = new Checkbox(column.getHeaderText(), true);
            toggle.addValueChangeListener(event -> {
                column.setVisible(event.getValue());
                updateCopies();
            });
            toggles.add(toggle);
        }
        return toggles;
    }

    private void updateCopies() {
        updateAllCopy();
        updateSelectedCopy();
    }

    private void updateAllCopy() {
        int count = Orders.count(filter.getValue());
        if (visibleColumns().isEmpty()) {
            allRows = null;
            summary.setText("Show at least one column to copy.");
        } else if (count == 0) {
            allRows = null;
            summary.setText("No orders match the filter.");
        } else if (count > MAX_ROWS) {
            allRows = null;
            summary.setText(String.format(Locale.US,
                    "%,d orders match. Filter them down to %,d or fewer "
                            + "to copy the table.",
                    count, MAX_ROWS));
        } else {
            allRows = table(
                    Orders.fetch(filter.getValue(), sortOrders(), 0, MAX_ROWS));
            summary.setText(
                    String.format(Locale.US, "Copy table copies %,d %s.", count,
                            count == 1 ? "row" : "rows"));
        }
        copyAll = replaceCopyButton(copyAll, "Copy table", allRows);
    }

    /**
     * The selected rows in the current sort order: the grid's selection is an
     * unordered set.
     */
    private void updateSelectedCopy() {
        List<Order> selected = new ArrayList<>(grid.getSelectedItems());
        selected.sort(Orders.comparator(sortOrders()));
        boolean copyable = !selected.isEmpty() && selected.size() <= MAX_ROWS
                && !visibleColumns().isEmpty();
        selectedRows = copyable ? table(selected.stream()) : null;
        String label;
        if (selected.isEmpty()) {
            label = "Copy selected rows";
        } else if (selected.size() > MAX_ROWS) {
            label = String.format(Locale.US,
                    "Select %,d rows or fewer to copy them", MAX_ROWS);
        } else {
            label = String.format(Locale.US, "Copy %,d selected %s",
                    selected.size(), selected.size() == 1 ? "row" : "rows");
        }
        copySelected = replaceCopyButton(copySelected, label, selectedRows);
    }

    /**
     * A new copy button bound to {@code table}, in place of {@code old}.
     * Binding again on {@code old} would add a second write next to the first
     * one, so the button is replaced instead (API-GAPS.md #2).
     */
    private Button replaceCopyButton(Button old, String label,
            @Nullable CopyTable table) {
        Button button = new Button(label, VaadinIcon.COPY_O.create());
        if (table == null) {
            button.setEnabled(false);
        } else {
            int rowCount = table.rows().size();
            Clipboard.onClick(button)
                    .write(ClipboardContent.create().text(table.tsv())
                            .html(table.html()),
                            copied -> Notification.show(String.format(Locale.US,
                                    "Copied %,d %s with %d columns", rowCount,
                                    rowCount == 1 ? "row" : "rows",
                                    table.headers().size())),
                            error -> Notification
                                    .show("Copy failed: " + error.message()));
        }
        actions.replace(old, button);
        return button;
    }

    private CopyTable table(Stream<Order> orders) {
        List<Grid.Column<Order>> columns = visibleColumns();
        List<String> headers = columns.stream().map(Grid.Column::getHeaderText)
                .toList();
        List<List<String>> rows = orders.map(order -> columns
                .stream().map(column -> Objects
                        .requireNonNull(cellText.get(column)).apply(order))
                .toList()).toList();
        return new CopyTable(headers, rows);
    }

    private List<Grid.Column<Order>> visibleColumns() {
        return columnOrder.stream().filter(Grid.Column::isVisible).toList();
    }

    /** The grid's current sort order, as the backend query gets it. */
    private List<QuerySortOrder> sortOrders() {
        return grid.getSortOrder().stream().flatMap(
                order -> order.getSorted().getSortOrder(order.getDirection()))
                .toList();
    }

    private static String formatTotal(Order order) {
        return NumberFormat.getCurrencyInstance(Locale.US)
                .format(order.total());
    }

    private static Component statusCell(Order order) {
        Span cell = new Span(statusIcon(order.status()).create(),
                new Span(order.status().label()));
        cell.addClassName("uc9-status");
        return cell;
    }

    private static VaadinIcon statusIcon(Order.Status status) {
        return switch (status) {
        case NEW -> VaadinIcon.STAR_O;
        case PAID -> VaadinIcon.CHECK;
        case SHIPPED -> VaadinIcon.TRUCK;
        case CANCELLED -> VaadinIcon.CLOSE_SMALL;
        };
    }
}
