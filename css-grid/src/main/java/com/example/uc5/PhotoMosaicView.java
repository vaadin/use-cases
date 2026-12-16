package com.example.uc5;

import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.vaadin.firitin.components.cssgrid.CssGrid;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC5 — Filling holes in a mosaic.
 * <p>
 * Photo tiles of mixed sizes. Placed in order, a large tile that does not fit
 * at the end of a row leaves a hole there. Dense packing lets later, smaller
 * tiles fill the holes. It changes the visual order but not the reading order,
 * which is fine for photos and wrong for text a user reads in sequence.
 */
@Route(value = "uc5", layout = MainLayout.class)
@PageTitle("UC5 — Filling holes in a mosaic")
@UseCaseDescription("A photo mosaic of mixed tile sizes that fills holes that large tiles leave")
@Menu(order = 5, title = "UC5 — Filling holes in a mosaic")
@StyleSheet("uc5.css")
public class PhotoMosaicView extends VerticalLayout {

    /**
     * The span of each tile, in columns and rows, in the order they are added.
     */
    private static final List<int[]> TILES = List.of(new int[] { 2, 2 },
            new int[] { 1, 1 }, new int[] { 2, 1 }, new int[] { 1, 2 },
            new int[] { 2, 2 }, new int[] { 1, 1 }, new int[] { 2, 1 },
            new int[] { 1, 1 }, new int[] { 1, 2 }, new int[] { 2, 2 },
            new int[] { 1, 1 }, new int[] { 2, 1 }, new int[] { 1, 1 },
            new int[] { 1, 1 });

    private final CssGrid mosaic = new CssGrid();

    public PhotoMosaicView() {
        addClassName("uc5-view");
        add(new H1("UC5 — Filling holes in a mosaic"));
        add(new Paragraph("The tiles are numbered in the order they are "
                + "added. Placed in that order, a wide tile that does not fit "
                + "at the end of a row starts a new one and leaves a hole. "
                + "Turn on dense packing: smaller tiles from later in the "
                + "list move up to fill most of the holes."));
        add(new Paragraph("Dense packing changes where tiles appear, not "
                + "the order a screen reader or the Tab key goes through "
                + "them. Use it for pictures, not for text that is read in "
                + "order."));

        Checkbox dense = new Checkbox("Fill the holes (dense packing)");

        mosaic.addClassName("uc5-mosaic");
        mosaic.setWidthFull();
        // tag::mosaic[]
        mosaic.setTemplateColumns("repeat(auto-fill, minmax(6rem, 1fr))");
        mosaic.setAutoRows("minmax(6rem, auto)");
        mosaic.setGap("0.5rem");
        for (int i = 0; i < TILES.size(); i++) {
            int[] span = TILES.get(i);
            Div tile = tile(i + 1);
            mosaic.add(tile).withColumnSpan(span[0]).withRowSpan(span[1]);
        }
        // CssGrid has no setter for grid-auto-flow.
        dense.addValueChangeListener(e -> mosaic.getStyle()
                .set("grid-auto-flow", e.getValue() ? "row dense" : "row"));
        // end::mosaic[]

        add(dense, mosaic);
        add(new BuiltWith("dense packing", "CSS grid · Viritin CssGrid").point(
                "Each tile gets add(tile).withColumnSpan(…).withRowSpan(…) and no position: the browser finds the next free cells.")
                .point("grid-auto-flow: row dense lets the browser go back and fill earlier holes with tiles that fit. CssGrid has no setter for it, so it is set through getStyle() (API-GAPS.md #9).")
                .point("setAutoRows(\"minmax(6rem, auto)\") matches the minimum column width, so a tile that spans two columns and two rows is about square.")
                .java("uc5/PhotoMosaicView", "mosaic"));
    }

    private static Div tile(int number) {
        Div tile = new Div(Integer.toString(number));
        tile.addClassNames("uc5-tile", "uc5-tile-" + (number % 6));
        return tile;
    }

    // Package-private test seam.
    CssGrid mosaic() {
        return mosaic;
    }
}
