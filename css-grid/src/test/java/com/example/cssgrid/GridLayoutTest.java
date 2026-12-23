package com.example.cssgrid;

import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridLayoutTest {

    private final GridLayout layout = new GridLayout();
    private final Div child = new Div();

    @Test
    void startsWithOneColumnAndTheDefaultSpacing() {
        assertEquals("grid", style("display"));
        assertNull(layout.getColumns());
        assertEquals("minmax(0, 1fr)", style("grid-template-columns"));
        assertEquals(GridLayout.DEFAULT_SPACING, style("column-gap"));
        assertEquals(GridLayout.DEFAULT_SPACING, style("row-gap"));
    }

    @Test
    void fixedColumnsAreEqualUnlessAColumnHasAWidthOrFlexGrow() {
        layout.setColumns(3);
        assertEquals("minmax(0, 1fr) minmax(0, 1fr) minmax(0, 1fr)",
                style("grid-template-columns"));

        layout.setColumnWidth(0, 12.5f, Unit.REM);
        layout.setColumnFlexGrow(1, 1.5);
        layout.setColumnFlexGrow(2, 0);
        assertEquals("12.5rem minmax(0, 1.5fr) auto",
                style("grid-template-columns"));
        assertEquals("12.5rem", layout.getColumnWidth(0));
        assertEquals(1.5, layout.getColumnFlexGrow(1));
        assertEquals(1, layout.getColumnFlexGrow(5));

        layout.setColumnWidth(0, null);
        assertEquals("minmax(0, 1fr) minmax(0, 1.5fr) auto",
                style("grid-template-columns"));
    }

    @Test
    void minimumColumnWidthMakesTheColumnsResponsive() {
        layout.setColumnWidth(0, "10rem");
        layout.setMinimumColumnWidth("240px");
        assertEquals("repeat(auto-fill, minmax(min(100%, 240px), 1fr))",
                style("grid-template-columns"),
                "column widths have no effect while responsive");

        layout.setColumns(3);
        assertEquals(
                "repeat(auto-fill, minmax(max(min(100%, 240px), "
                        + "(100% - 2 * var(--vaadin-gap-s, 8px)) / 3), 1fr))",
                style("grid-template-columns"),
                "the number of columns becomes a maximum");

        layout.setSpacing("2rem");
        assertEquals(
                "repeat(auto-fill, minmax(max(min(100%, 240px), "
                        + "(100% - 2 * 2rem) / 3), 1fr))",
                style("grid-template-columns"),
                "the maximum follows the spacing");

        layout.setColumnSpacing("1rem");
        assertEquals(
                "repeat(auto-fill, minmax(max(min(100%, 240px), "
                        + "(100% - 2 * 1rem) / 3), 1fr))",
                style("grid-template-columns"),
                "the column spacing wins over the spacing");
    }

    @Test
    void onlyConfiguredRowsAreDeclared() {
        assertNull(style("grid-template-rows"));
        layout.setRowHeight(2, "3rem");
        layout.setRowFlexGrow(0, 1);
        assertEquals("1fr auto 3rem", style("grid-template-rows"));
        assertEquals(0, layout.getRowFlexGrow(1));

        layout.setMinimumRowHeight("6rem");
        assertEquals("minmax(6rem, 1fr) minmax(6rem, auto) 3rem",
                style("grid-template-rows"));
        assertEquals("minmax(6rem, auto)", style("grid-auto-rows"));
    }

    @Test
    void spacingCanBeSetPerDirection() {
        layout.setSpacing(1, Unit.REM);
        layout.setRowSpacing("0");
        assertEquals("1rem", style("column-gap"));
        assertEquals("0", style("row-gap"));

        layout.setSpacing(null);
        assertEquals(GridLayout.DEFAULT_SPACING, style("column-gap"));
    }

    @Test
    void denseLayoutFillsHoles() {
        assertFalse(layout.isDenseLayout());
        layout.setDenseLayout(true);
        assertEquals("row dense", style("grid-auto-flow"));
        assertTrue(layout.isDenseLayout());
    }

    @Test
    void positionAndSpanAreWrittenAsLonghandsCountedFromOne() {
        layout.add(child);
        layout.setColumn(child, 2);
        layout.setRow(child, 0);
        layout.setColspan(child, 3);
        layout.setRowspan(child, 2);
        assertEquals("3", child.getStyle().get("grid-column-start"));
        assertEquals("span 3", child.getStyle().get("grid-column-end"));
        assertEquals("1", child.getStyle().get("grid-row-start"));
        assertEquals("span 2", child.getStyle().get("grid-row-end"));
        assertEquals(2, layout.getColumn(child));

        layout.setColumn(child, null);
        layout.setColspan(child, 1);
        assertNull(child.getStyle().get("grid-column-start"));
        assertNull(child.getStyle().get("grid-column-end"));
        assertNull(layout.getColumn(child));
    }

    @Test
    void colspanFullOverridesColumnAndColspanUntilTurnedOff() {
        layout.add(child);
        layout.setColumn(child, 1);
        layout.setColspan(child, 2);
        layout.setColspanFull(child);
        assertEquals("1", child.getStyle().get("grid-column-start"));
        assertEquals("-1", child.getStyle().get("grid-column-end"));
        assertTrue(layout.isColspanFull(child));

        layout.setColspanFull(child, false);
        assertEquals("2", child.getStyle().get("grid-column-start"));
        assertEquals("span 2", child.getStyle().get("grid-column-end"));
    }

    @Test
    void alignmentUsesTheFlexComponentValues() {
        layout.add(child);
        layout.setDefaultVerticalComponentAlignment(Alignment.CENTER);
        layout.setDefaultHorizontalComponentAlignment(Alignment.START);
        layout.setHorizontalComponentAlignment(Alignment.END, child);
        layout.setVerticalComponentAlignment(Alignment.BASELINE, child);
        assertEquals("center", style("align-items"));
        assertEquals("start", style("justify-items"));
        assertEquals("end", child.getStyle().get("justify-self"));
        assertEquals("baseline", child.getStyle().get("align-self"));
        assertEquals(Alignment.END,
                layout.getHorizontalComponentAlignment(child));
        assertEquals(Alignment.BASELINE,
                layout.getVerticalComponentAlignment(child));

        layout.setHorizontalComponentAlignment(Alignment.AUTO, child);
        assertNull(child.getStyle().get("justify-self"));
    }

    @Test
    void invalidValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> layout.setColumns(0));
        assertThrows(IllegalArgumentException.class,
                () -> layout.setColumnWidth(-1, "1rem"));
        assertThrows(IllegalArgumentException.class,
                () -> layout.setColumnFlexGrow(0, -1));
        assertThrows(IllegalArgumentException.class,
                () -> layout.setRowFlexGrow(0, Double.NaN));
        assertThrows(IllegalArgumentException.class,
                () -> layout.setRowFlexGrow(0, Double.POSITIVE_INFINITY));
        assertThrows(IllegalArgumentException.class,
                () -> layout.setRowspan(child, 0));
        assertThrows(IllegalArgumentException.class,
                () -> layout.setColspan(child, 0));
    }

    private String style(String property) {
        return layout.getStyle().get(property);
    }
}
