package com.example.cssgrid;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.dom.Style;
import com.vaadin.flow.function.SerializableConsumer;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.local.ValueSignal;

/**
 * A layout that places its children on a CSS grid.
 * <p>
 * The typed setters cover the common cases: {@link #setColumns(Track...)},
 * {@link #setAreas(String...)}, {@link #add(Component, Placement)} and so on.
 * Every setter that takes tracks also takes the CSS value as a string, and
 * {@link #getStyle()} reaches every grid property the class does not model.
 * They write the same inline style, so the call made last wins.
 * <p>
 * A child's {@link Placement} is written to the child's own style. It stays
 * there when the child is removed from the layout.
 */
@Tag("div")
public class GridLayout extends Component
        implements HasComponents, HasSize, HasStyle {

    /** How the grid places items that have no explicit position. */
    public enum AutoFlow {
        /** Row by row, leaving holes where a large item does not fit. */
        ROW("row"),
        /** Column by column. */
        COLUMN("column"),
        /** Row by row, filling holes with later, smaller items. */
        ROW_DENSE("row dense"),
        /** Column by column, filling holes with later, smaller items. */
        COLUMN_DENSE("column dense");

        private final String css;

        AutoFlow(String css) {
            this.css = css;
        }
    }

    /**
     * A layout the grid switches to when it is at least {@code minWidth} pixels
     * wide.
     *
     * @param name
     *            a name to show, such as {@code "wide"}
     * @param minWidth
     *            the smallest width of the grid itself, in pixels, at which the
     *            breakpoint applies
     * @param layout
     *            changes the grid for this breakpoint; it runs each time the
     *            breakpoint becomes active
     */
    public record Breakpoint(String name, int minWidth,
            SerializableConsumer<GridLayout> layout) implements Serializable {
    }

    private final ValueSignal<List<Breakpoint>> breakpoints = new ValueSignal<>(
            List.of());
    private @Nullable Signal<@Nullable Breakpoint> activeBreakpoint;

    public GridLayout() {
        getStyle().setDisplay(Style.Display.GRID);
    }

    public GridLayout(Component... children) {
        this();
        add(children);
    }

    /** Sets the column tracks, such as {@code px(200), fr(1)}. */
    public void setColumns(Track... tracks) {
        setColumns(Track.join(tracks));
    }

    /** Sets {@code grid-template-columns} to a CSS value as it is. */
    public void setColumns(String template) {
        getStyle().set("grid-template-columns", template);
    }

    /** The {@code grid-template-columns} value, or {@code null} if not set. */
    public @Nullable String getColumns() {
        return getStyle().get("grid-template-columns");
    }

    /** Sets the row tracks. */
    public void setRows(Track... tracks) {
        setRows(Track.join(tracks));
    }

    /** Sets {@code grid-template-rows} to a CSS value as it is. */
    public void setRows(String template) {
        getStyle().set("grid-template-rows", template);
    }

    /** The {@code grid-template-rows} value, or {@code null} if not set. */
    public @Nullable String getRows() {
        return getStyle().get("grid-template-rows");
    }

    /** Sets the size of rows the grid creates for items beyond the template. */
    public void setAutoRows(Track... tracks) {
        setAutoRows(Track.join(tracks));
    }

    /** Sets {@code grid-auto-rows} to a CSS value as it is. */
    public void setAutoRows(String tracks) {
        getStyle().set("grid-auto-rows", tracks);
    }

    /** The {@code grid-auto-rows} value, or {@code null} if not set. */
    public @Nullable String getAutoRows() {
        return getStyle().get("grid-auto-rows");
    }

    /**
     * Names the areas of the grid, one string per row, such as
     * {@code setAreas("header header", "nav main")}. Each row names the same
     * number of columns; a {@code .} leaves a cell unnamed. Place an item in an
     * area with {@link Placement#area(String)}.
     */
    public void setAreas(String... rows) {
        if (rows.length == 0) {
            getStyle().remove("grid-template-areas");
            return;
        }
        for (String row : rows) {
            if (row.contains("\"")) {
                throw new IllegalArgumentException(
                        "an area row can not contain quotes: " + row);
            }
        }
        getStyle().set("grid-template-areas", Arrays.stream(rows)
                .map(row -> '"' + row + '"').collect(Collectors.joining(" ")));
    }

    /** The {@code grid-template-areas} value, or {@code null} if not set. */
    public @Nullable String getAreas() {
        return getStyle().get("grid-template-areas");
    }

    /**
     * Sets the space between rows and between columns, such as {@code "1rem"}.
     */
    public void setGap(String gap) {
        getStyle().setGap(gap);
    }

    /** Sets how items without an explicit position are placed. */
    public void setAutoFlow(AutoFlow autoFlow) {
        getStyle().set("grid-auto-flow", autoFlow.css);
    }

    /** How items without an explicit position are placed. */
    public AutoFlow getAutoFlow() {
        String css = getStyle().get("grid-auto-flow");
        return Arrays.stream(AutoFlow.values())
                .filter(flow -> flow.css.equals(css)).findFirst()
                .orElse(AutoFlow.ROW);
    }

    /** Adds a child and places it. */
    public void add(Component child, Placement placement) {
        add(child);
        setPlacement(child, placement);
    }

    /**
     * Places a child, replacing its earlier placement. The child does not have
     * to be added yet.
     */
    public void setPlacement(Component child, Placement placement) {
        Objects.requireNonNull(placement, "placement can not be null");
        ComponentUtil.setData(child, Placement.class, placement);
        Style style = child.getStyle();
        // An area is written to the longhands instead of the grid-area
        // shorthand: the shorthand also sets them, and Flow does not keep the
        // order of style changes made in one round trip.
        String area = placement.area();
        set(style, "grid-column", area != null ? area : placement.column());
        set(style, "grid-row", area != null ? area : placement.row());
        Placement.Align vertical = placement.verticalAlignment();
        Placement.Align horizontal = placement.horizontalAlignment();
        set(style, "place-self", vertical == null && horizontal == null ? null
                : css(vertical) + " " + css(horizontal));
    }

    /** The child's placement; {@link Placement#auto()} if it has none. */
    public Placement getPlacement(Component child) {
        Placement placement = ComponentUtil.getData(child, Placement.class);
        return placement == null ? Placement.auto() : placement;
    }

    /**
     * Switches the layout by the width of the grid itself, not of the window.
     * The breakpoint with the largest {@code minWidth} the grid reaches is
     * active, and its layout runs each time it becomes active. Each layout
     * should therefore set everything that the other breakpoints change.
     * <p>
     * The browser reports the grid's width to the server, so the switch takes a
     * round trip. Until the first report the width counts as 0: give a
     * breakpoint with {@code minWidth} 0 for that, or the grid keeps the layout
     * set outside the breakpoints.
     */
    public void setBreakpoints(Breakpoint... breakpoints) {
        this.breakpoints.set(Arrays.stream(breakpoints)
                .sorted(Comparator.comparingInt(Breakpoint::minWidth))
                .toList());
        activeBreakpointSignal();
    }

    /**
     * The active breakpoint from {@link #setBreakpoints(Breakpoint...)}, or
     * {@code null} if none applies.
     */
    public Signal<@Nullable Breakpoint> activeBreakpointSignal() {
        if (activeBreakpoint == null) {
            Signal<@Nullable Breakpoint> active = Signal.computed(() -> {
                int width = getElement().sizeSignal().get().width();
                Breakpoint match = null;
                for (Breakpoint breakpoint : breakpoints.get()) {
                    if (breakpoint.minWidth() <= width) {
                        match = breakpoint;
                    }
                }
                return match;
            });
            activeBreakpoint = active;
            Signal.effect(this, () -> {
                Breakpoint breakpoint = active.get();
                if (breakpoint != null) {
                    breakpoint.layout().accept(this);
                }
            });
        }
        return activeBreakpoint;
    }

    private static String css(Placement.@Nullable Align alignment) {
        return alignment == null ? "stretch" : alignment.css();
    }

    private static void set(Style style, String property,
            @Nullable String value) {
        if (value == null) {
            style.remove(property);
        } else {
            style.set(property, value);
        }
    }
}
