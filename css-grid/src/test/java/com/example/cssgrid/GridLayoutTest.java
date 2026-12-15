package com.example.cssgrid;

import org.junit.jupiter.api.Test;

import com.vaadin.flow.component.html.Div;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GridLayoutTest {

    private final GridLayout grid = new GridLayout();

    @Test
    void isAGridContainer() {
        assertEquals("grid", grid.getStyle().get("display"));
    }

    @Test
    void typedTracksAreWrittenAsCss() {
        grid.setColumns(Track.lines("full-start"),
                Track.autoFill(Track.minmax(Track.rem(12.5), Track.fr(1))),
                Track.repeat(2, Track.px(100), Track.maxContent()));
        assertEquals("[full-start] repeat(auto-fill, minmax(12.5rem, 1fr)) "
                + "repeat(2, 100px max-content)", grid.getColumns());

        grid.setRows(Track.auto(), Track.autoFit(Track.minContent()));
        assertEquals("auto repeat(auto-fit, min-content)", grid.getRows());
    }

    @Test
    void aCssStringReplacesTheTypedTracks() {
        grid.setColumns(Track.fr(1));
        grid.setColumns("subgrid [a] [b]");
        assertEquals("subgrid [a] [b]", grid.getColumns());
    }

    @Test
    void areasAreQuotedPerRow() {
        grid.setAreas("header header", "nav main");
        assertEquals("\"header header\" \"nav main\"", grid.getAreas());

        grid.setAreas();
        assertNull(grid.getAreas());
    }

    @Test
    void anAreaRowWithAQuoteIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> grid.setAreas("a\" b"));
    }

    @Test
    void autoFlowIsReadBack() {
        assertEquals(GridLayout.AutoFlow.ROW, grid.getAutoFlow());
        grid.setAutoFlow(GridLayout.AutoFlow.COLUMN_DENSE);
        assertEquals("column dense", grid.getStyle().get("grid-auto-flow"));
        assertEquals(GridLayout.AutoFlow.COLUMN_DENSE, grid.getAutoFlow());
    }

    @Test
    void placementIsWrittenToTheChildAndReplacedAsAWhole() {
        Div child = new Div();
        grid.add(child, Placement.column(3).withRows(5, 9)
                .withAlignment(Placement.Align.END, Placement.Align.CENTER));
        assertEquals("3", child.getStyle().get("grid-column"));
        assertEquals("5 / 9", child.getStyle().get("grid-row"));
        assertEquals("end center", child.getStyle().get("place-self"));

        grid.setPlacement(child, Placement.area("main"));
        assertEquals("main", child.getStyle().get("grid-area"));
        assertNull(child.getStyle().get("grid-column"));
        assertNull(child.getStyle().get("grid-row"));
        assertNull(child.getStyle().get("place-self"));
        assertEquals(Placement.area("main"), grid.getPlacement(child));
    }

    @Test
    void aChildWithoutPlacementIsPlacedAutomatically() {
        Div child = new Div();
        grid.add(child);
        assertEquals(Placement.auto(), grid.getPlacement(child));
    }

    @Test
    void spanOfOneTrackIsLeftToTheGrid() {
        assertEquals(new Placement("span 2", "auto", null, null, null),
                Placement.span(2, 1));
        assertThrows(IllegalArgumentException.class,
                () -> Placement.span(0, 1));
    }

    @Test
    void rowsMustEndAfterTheyStart() {
        assertThrows(IllegalArgumentException.class,
                () -> Placement.column(2).withRows(4, 4));
    }
}
