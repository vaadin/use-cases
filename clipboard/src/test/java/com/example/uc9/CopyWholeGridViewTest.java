package com.example.uc9;

import java.math.BigDecimal;
import java.util.List;

import com.example.ClipboardTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.grid.ColumnReorderEvent;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridSortOrder;
import com.vaadin.flow.component.notification.Notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = CopyWholeGridView.class)
class CopyWholeGridViewTest extends SpringBrowserlessTest {

    @Test
    void moreMatchingRowsThanACopyHoldsDisablesCopyTable() {
        CopyWholeGridView view = navigate(CopyWholeGridView.class);

        assertNull(view.allRows);
        assertFalse(view.copyAll.isEnabled());
        assertEquals("1,500 orders match. Filter them down to 1,000 or fewer "
                + "to copy the table.", view.summary.getText());
    }

    @Test
    void copyTableHoldsEveryMatchingRowInTheSortOrderWithTheVisibleColumns() {
        CopyWholeGridView view = navigate(CopyWholeGridView.class);
        Button before = view.copyAll;

        test(view.filter).setValue("initech");
        view.grid.sort(GridSortOrder.desc(column(view, "total")).build());
        test(columnToggle("Product")).click();
        // A drag in the browser: the grid's own column order stays as it
        // was, only the event carries the order the user sees.
        ComponentUtil.fireEvent(view.grid, new ColumnReorderEvent<>(view.grid,
                true,
                List.of(column(view, "customer"), column(view, "total"),
                        column(view, "number"), column(view, "product"),
                        column(view, "quantity"), column(view, "status"),
                        column(view, "ordered"))));

        CopyTable copy = view.allRows;
        assertNotNull(copy);
        assertEquals(List.of("Customer", "Total", "Order", "Qty", "Status",
                "Ordered"), copy.headers());
        // All matching rows come from the backend, not only the rows the
        // grid has loaded.
        assertEquals(Orders.count("initech"), copy.rows().size());
        assertTrue(copy.rows().size() > 50);
        assertTrue(copy.rows().stream()
                .allMatch(row -> row.getFirst().equals("Initech")));
        List<BigDecimal> totals = copy.rows().stream()
                .map(row -> new BigDecimal(
                        row.get(1).replace("$", "").replace(",", "")))
                .toList();
        assertEquals(totals.stream().sorted((a, b) -> b.compareTo(a)).toList(),
                totals);
        // The rendered status column is copied as the label it shows.
        assertTrue(copy.rows().stream()
                .allMatch(row -> List.of("New", "Paid", "Shipped", "Cancelled")
                        .contains(row.get(4))));

        assertTrue(view.copyAll.isEnabled());
        assertFalse(before.isAttached(),
                "the button bound to the old content must be gone");
        assertEquals("Copy table copies " + copy.rows().size() + " rows.",
                view.summary.getText());
    }

    @Test
    void nothingToCopyDisablesTheCopyButtons() {
        CopyWholeGridView view = navigate(CopyWholeGridView.class);

        assertNull(view.selectedRows);
        assertFalse(view.copySelected.isEnabled());
        assertEquals("Copy selected rows", view.copySelected.getText());

        test(view.filter).setValue("no such order");

        assertNull(view.allRows);
        assertFalse(view.copyAll.isEnabled());
        assertEquals("No orders match the filter.", view.summary.getText());
    }

    @Test
    void copySelectedRowsHoldsTheSelectionInTheSortOrder() {
        CopyWholeGridView view = navigate(CopyWholeGridView.class);
        List<Order> orders = Orders.fetch("", List.of(), 0, 3).toList();

        orders.forEach(view.grid::select);
        view.grid.sort(GridSortOrder.desc(column(view, "number")).build());

        CopyTable copy = view.selectedRows;
        assertNotNull(copy);
        assertEquals(List.of("10003", "10002", "10001"),
                copy.rows().stream().map(List::getFirst).toList());
        assertEquals("Copy 3 selected rows", view.copySelected.getText());
        assertTrue(view.copySelected.isEnabled());
    }

    @Test
    void aSuccessfulCopyTellsHowManyRowsWereCopied() {
        CopyWholeGridView view = navigate(CopyWholeGridView.class);
        test(view.filter).setValue("Hooli");
        CopyTable copy = view.allRows;
        assertNotNull(copy);

        ClipboardTestSupport.reportCopied(view.copyAll, copy.tsv());

        assertEquals("Copied " + copy.rows().size() + " rows with 7 columns",
                test(find(Notification.class).single()).getText());
    }

    private static Grid.Column<Order> column(CopyWholeGridView view,
            String key) {
        return view.grid.getColumnByKey(key);
    }

    private Checkbox columnToggle(String label) {
        return findInView(Checkbox.class).all().stream()
                .filter(checkbox -> label.equals(checkbox.getLabel()))
                .findFirst().orElseThrow();
    }
}
