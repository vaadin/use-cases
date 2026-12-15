package com.example.cssgrid;

import com.example.ElementSizeSimulator;
import com.example.cssgrid.GridLayout.Breakpoint;
import org.junit.jupiter.api.Test;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Div;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GridLayoutTest extends BrowserlessTest {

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
        // The area goes to the longhands, not the grid-area shorthand that
        // would overlap with them.
        assertEquals("main", child.getStyle().get("grid-column"));
        assertEquals("main", child.getStyle().get("grid-row"));
        assertNull(child.getStyle().get("grid-area"));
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
    void anAlignmentThatIsNotGivenStretches() {
        Div child = new Div();
        grid.add(child,
                new Placement(null, null, null, Placement.Align.END, null));
        assertEquals("end stretch", child.getStyle().get("place-self"));
    }

    @Test
    void rowsTakeNegativeLinesButNotZeroOrTheSameLine() {
        assertEquals("1 / -1", Placement.column(2).withRows(1, -1).row());
        assertThrows(IllegalArgumentException.class,
                () -> Placement.column(2).withRows(4, 4));
        assertThrows(IllegalArgumentException.class,
                () -> Placement.column(2).withRows(0, 3));
    }

    @Test
    void anAreaCanNotBeCombinedWithLines() {
        assertThrows(IllegalArgumentException.class,
                () -> Placement.area("main").withRows(1, 3));
    }

    @Test
    void emptyOrInvalidTrackListsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Track.repeat(0, Track.fr(1)));
        assertThrows(IllegalArgumentException.class, () -> Track.lines());
        assertThrows(IllegalArgumentException.class,
                () -> grid.setColumns(new Track[0]));
    }

    @Test
    void autoRowsTakeTracksOrCss() {
        grid.setAutoRows(Track.minmax(Track.rem(6), Track.auto()));
        assertEquals("minmax(6rem, auto)", grid.getAutoRows());
        grid.setAutoRows("100px");
        assertEquals("100px", grid.getAutoRows());
    }

    @Test
    void widestBreakpointThatFitsIsActiveWhateverTheOrder() {
        UI.getCurrent().add(grid);
        grid.setBreakpoints(
                new Breakpoint("wide", 900, g -> g.setColumns("wide")),
                new Breakpoint("narrow", 0, g -> g.setColumns("narrow")),
                new Breakpoint("medium", 600, g -> g.setColumns("medium")));
        runPendingSignalsTasks();
        assertEquals("narrow", grid.getColumns());

        ElementSizeSimulator.report(grid, 950, 100);
        runPendingSignalsTasks();
        assertEquals("wide", grid.getColumns());
        assertEquals("wide", grid.activeBreakpointSignal().peek().name());

        ElementSizeSimulator.report(grid, 600, 100);
        runPendingSignalsTasks();
        assertEquals("medium", grid.getColumns());
    }

    @Test
    void belowEveryBreakpointTheGridKeepsItsLayout() {
        UI.getCurrent().add(grid);
        grid.setColumns("own");
        grid.setBreakpoints(
                new Breakpoint("medium", 600, g -> g.setColumns("medium")));
        runPendingSignalsTasks();
        assertNull(grid.activeBreakpointSignal().peek());
        assertEquals("own", grid.getColumns());

        ElementSizeSimulator.report(grid, 700, 100);
        runPendingSignalsTasks();
        ElementSizeSimulator.report(grid, 300, 100);
        runPendingSignalsTasks();
        assertNull(grid.activeBreakpointSignal().peek());
        assertEquals("medium", grid.getColumns());
    }
}
