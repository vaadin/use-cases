package com.example.cssgrid;

import java.io.Serializable;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.ClickNotifier;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.HasComponents;
import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.HasStyle;
import com.vaadin.flow.component.Tag;
import com.vaadin.flow.component.Unit;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.dom.Style;

/**
 * A layout that arranges components in columns and rows, so content lines up in
 * two directions at once without nesting layouts.
 * <p>
 * Components fill the cells in the order they are added, and the layout starts
 * a new row when the previous one is full. Without any configuration the layout
 * has one column and the default spacing. Rows are added as components need
 * them.
 * <p>
 * The layout sets or removes the {@code grid-template-columns},
 * {@code grid-template-rows}, {@code grid-auto-rows}, {@code grid-auto-flow}
 * and gap styles itself, so leave those to the Java API. Any other grid
 * property is within reach through {@link #getStyle()}. Span, position and
 * alignment of a component are stored as styles on the component, as with
 * {@code FlexLayout}. They stay when the component is removed from the layout.
 */
@Tag("div")
public class GridLayout extends Component
        implements HasComponents, HasSize, HasStyle, ClickNotifier<GridLayout> {

    /** The spacing between cells when none is set. */
    public static final String DEFAULT_SPACING = "var(--vaadin-gap-s, 8px)";

    private @Nullable Integer columns;
    private @Nullable String minimumColumnWidth;
    private final TreeMap<Integer, String> columnWidths = new TreeMap<>();
    private final TreeMap<Integer, Double> columnFlexGrows = new TreeMap<>();
    private final TreeMap<Integer, String> rowHeights = new TreeMap<>();
    private final TreeMap<Integer, Double> rowFlexGrows = new TreeMap<>();
    private @Nullable String minimumRowHeight;
    private boolean denseLayout;
    private @Nullable String spacing;
    private @Nullable String columnSpacing;
    private @Nullable String rowSpacing;
    private Alignment defaultHorizontalAlignment = Alignment.STRETCH;
    private Alignment defaultVerticalAlignment = Alignment.STRETCH;

    /**
     * Where a component sits and how it is aligned; stored on the component.
     */
    private static final class Cell implements Serializable {
        private @Nullable Integer column;
        private @Nullable Integer row;
        private int colspan = 1;
        private int rowspan = 1;
        private boolean colspanFull;
        private Alignment horizontalAlignment = Alignment.AUTO;
        private Alignment verticalAlignment = Alignment.AUTO;
    }

    /** Creates a layout with one column. */
    public GridLayout() {
        getStyle().setDisplay(Style.Display.GRID);
        updateColumns();
        updateRows();
        updateSpacing();
    }

    /** Creates a layout with the given number of equally wide columns. */
    public GridLayout(int columns) {
        this();
        setColumns(columns);
    }

    /** Creates a layout with one column and adds the given components. */
    public GridLayout(Component... children) {
        this();
        add(children);
    }

    // Columns and rows

    /**
     * Sets the number of columns. While a minimum column width is set, this is
     * the maximum number of columns.
     *
     * @param columns
     *            the number of columns, at least 1, or {@code null} for one
     *            column, or as many as fit with a minimum column width
     */
    public void setColumns(@Nullable Integer columns) {
        if (columns != null && columns < 1) {
            throw new IllegalArgumentException(
                    "a layout has at least 1 column, was " + columns);
        }
        this.columns = columns;
        updateColumns();
    }

    /** The number of columns, or {@code null} if not set. */
    public @Nullable Integer getColumns() {
        return columns;
    }

    /**
     * Makes the number of columns depend on the width of the layout itself: no
     * column gets narrower than this, and the columns share the width that is
     * left. With {@link #setColumns(Integer)} the layout has at most that many
     * columns. While it is set, column widths and column flex grows have no
     * effect.
     *
     * @param width
     *            a CSS length, or {@code null} for a fixed number of columns
     */
    public void setMinimumColumnWidth(@Nullable String width) {
        minimumColumnWidth = width;
        updateColumns();
    }

    /** @see #setMinimumColumnWidth(String) */
    public void setMinimumColumnWidth(float width, Unit unit) {
        setMinimumColumnWidth(css(width, unit));
    }

    /** The minimum column width, or {@code null} if not set. */
    public @Nullable String getMinimumColumnWidth() {
        return minimumColumnWidth;
    }

    /**
     * Gives one column a fixed width. Columns count from 0. A column at or
     * beyond the number of columns is not affected.
     *
     * @param width
     *            a CSS length, or {@code null} to use the column's flex grow
     */
    public void setColumnWidth(int column, @Nullable String width) {
        put(columnWidths, checkIndex(column), width);
        updateColumns();
    }

    /** @see #setColumnWidth(int, String) */
    public void setColumnWidth(int column, float width, Unit unit) {
        setColumnWidth(column, css(width, unit));
    }

    /** The fixed width of a column, or {@code null} if not set. */
    public @Nullable String getColumnWidth(int column) {
        return columnWidths.get(column);
    }

    /**
     * Sets a column's share of the width that the columns with a fixed width
     * leave. The default is 1. A column with 2 is twice as wide as a column
     * with 1, and a column with 0 is as wide as its content.
     *
     * @throws IllegalArgumentException
     *             if the value is negative, infinite or NaN
     */
    public void setColumnFlexGrow(int column, double flexGrow) {
        columnFlexGrows.put(checkIndex(column), checkFlexGrow(flexGrow));
        updateColumns();
    }

    /** A column's flex grow; 1 if not set. */
    public double getColumnFlexGrow(int column) {
        return columnFlexGrows.getOrDefault(column, 1.0);
    }

    /**
     * Gives one row a fixed height. Rows count from 0.
     *
     * @param height
     *            a CSS length, or {@code null} to use the row's flex grow
     */
    public void setRowHeight(int row, @Nullable String height) {
        put(rowHeights, checkIndex(row), height);
        updateRows();
    }

    /** @see #setRowHeight(int, String) */
    public void setRowHeight(int row, float height, Unit unit) {
        setRowHeight(row, css(height, unit));
    }

    /** The fixed height of a row, or {@code null} if not set. */
    public @Nullable String getRowHeight(int row) {
        return rowHeights.get(row);
    }

    /**
     * Sets a row's share of the height that the other rows leave. The default
     * is 0: the row is as high as its content. It only has an effect when the
     * layout has a height.
     *
     * @throws IllegalArgumentException
     *             if the value is negative, infinite or NaN
     */
    public void setRowFlexGrow(int row, double flexGrow) {
        rowFlexGrows.put(checkIndex(row), checkFlexGrow(flexGrow));
        updateRows();
    }

    /** A row's flex grow; 0 if not set. */
    public double getRowFlexGrow(int row) {
        return rowFlexGrows.getOrDefault(row, 0.0);
    }

    /**
     * Keeps rows at least this high; rows with more content still grow. Rows
     * with a fixed height keep it.
     *
     * @param height
     *            a CSS length, or {@code null} to size rows by their content
     */
    public void setMinimumRowHeight(@Nullable String height) {
        minimumRowHeight = height;
        updateRows();
    }

    /** @see #setMinimumRowHeight(String) */
    public void setMinimumRowHeight(float height, Unit unit) {
        setMinimumRowHeight(css(height, unit));
    }

    /** The minimum row height, or {@code null} if not set. */
    public @Nullable String getMinimumRowHeight() {
        return minimumRowHeight;
    }

    /**
     * Lets later components fill the cells that a wide or tall component left
     * empty. It changes the visual order only: keyboard navigation and screen
     * readers still follow the order the components were added in.
     */
    public void setDenseLayout(boolean denseLayout) {
        this.denseLayout = denseLayout;
        getStyle().set("grid-auto-flow", denseLayout ? "row dense" : "row");
    }

    /** Whether later components fill empty cells. */
    public boolean isDenseLayout() {
        return denseLayout;
    }

    // Spacing and alignment

    /**
     * Sets the space between columns and between rows. There is no spacing
     * around the outer edge.
     *
     * @param spacing
     *            a CSS length, or {@code null} for {@link #DEFAULT_SPACING}
     */
    public void setSpacing(@Nullable String spacing) {
        this.spacing = spacing;
        updateSpacing();
        // The responsive columns subtract the spacing from the width.
        updateColumns();
    }

    /** @see #setSpacing(String) */
    public void setSpacing(float spacing, Unit unit) {
        setSpacing(css(spacing, unit));
    }

    /** The spacing, or {@code null} if the default is used. */
    public @Nullable String getSpacing() {
        return spacing;
    }

    /**
     * Sets the space between columns only.
     *
     * @param spacing
     *            a CSS length, or {@code null} to use
     *            {@link #setSpacing(String)}
     */
    public void setColumnSpacing(@Nullable String spacing) {
        columnSpacing = spacing;
        updateSpacing();
        // The responsive columns subtract the spacing from the width.
        updateColumns();
    }

    /** @see #setColumnSpacing(String) */
    public void setColumnSpacing(float spacing, Unit unit) {
        setColumnSpacing(css(spacing, unit));
    }

    /** The column spacing, or {@code null} if the spacing is used. */
    public @Nullable String getColumnSpacing() {
        return columnSpacing;
    }

    /**
     * Sets the space between rows only.
     *
     * @param spacing
     *            a CSS length, or {@code null} to use
     *            {@link #setSpacing(String)}
     */
    public void setRowSpacing(@Nullable String spacing) {
        rowSpacing = spacing;
        updateSpacing();
    }

    /** @see #setRowSpacing(String) */
    public void setRowSpacing(float spacing, Unit unit) {
        setRowSpacing(css(spacing, unit));
    }

    /** The row spacing, or {@code null} if the spacing is used. */
    public @Nullable String getRowSpacing() {
        return rowSpacing;
    }

    /**
     * Sets how all components are aligned horizontally inside their cells.
     * {@link Alignment#AUTO} stands for the default, {@code STRETCH}.
     */
    public void setDefaultHorizontalComponentAlignment(Alignment alignment) {
        defaultHorizontalAlignment = Objects.requireNonNull(alignment);
        set(getStyle(), "justify-items", css(alignment));
    }

    /** How components are aligned horizontally by default. */
    public Alignment getDefaultHorizontalComponentAlignment() {
        return defaultHorizontalAlignment;
    }

    /**
     * Sets how all components are aligned vertically inside their cells.
     * {@link Alignment#AUTO} stands for the default, {@code STRETCH}.
     */
    public void setDefaultVerticalComponentAlignment(Alignment alignment) {
        defaultVerticalAlignment = Objects.requireNonNull(alignment);
        set(getStyle(), "align-items", css(alignment));
    }

    /** How components are aligned vertically by default. */
    public Alignment getDefaultVerticalComponentAlignment() {
        return defaultVerticalAlignment;
    }

    // Per component

    /**
     * Sets how many columns a component spans. A component that spans more
     * columns than the layout has adds columns, and the layout overflows: use
     * {@link #setColspanFull(Component...)} for a full row in a layout with a
     * minimum column width.
     */
    public void setColspan(Component component, int colspan) {
        cell(component).colspan = checkSpan(colspan);
        updateCell(component);
    }

    /** How many columns a component spans; 1 if not set. */
    public int getColspan(Component component) {
        return cell(component).colspan;
    }

    /**
     * Makes components span all columns, whatever their number is. While it is
     * on, the component's column and colspan have no effect.
     */
    public void setColspanFull(Component... components) {
        for (Component component : components) {
            cell(component).colspanFull = true;
            updateCell(component);
        }
    }

    /**
     * Turns {@link #setColspanFull(Component...)} on or off for a component.
     */
    public void setColspanFull(Component component, boolean colspanFull) {
        cell(component).colspanFull = colspanFull;
        updateCell(component);
    }

    /** Whether a component spans all columns. */
    public boolean isColspanFull(Component component) {
        return cell(component).colspanFull;
    }

    /** Sets how many rows a component spans. */
    public void setRowspan(Component component, int rowspan) {
        cell(component).rowspan = checkSpan(rowspan);
        updateCell(component);
    }

    /** How many rows a component spans; 1 if not set. */
    public int getRowspan(Component component) {
        return cell(component).rowspan;
    }

    /**
     * Puts a component in a given column, counted from 0.
     *
     * @param column
     *            the column, or {@code null} to let the layout decide
     */
    public void setColumn(Component component, @Nullable Integer column) {
        cell(component).column = column == null ? null : checkIndex(column);
        updateCell(component);
    }

    /** The column of a component, or {@code null} if the layout decides. */
    public @Nullable Integer getColumn(Component component) {
        return cell(component).column;
    }

    /**
     * Puts a component in a given row, counted from 0. Components that have
     * both a column and a row can share a cell; the one added later is drawn on
     * top.
     *
     * @param row
     *            the row, or {@code null} to let the layout decide
     */
    public void setRow(Component component, @Nullable Integer row) {
        cell(component).row = row == null ? null : checkIndex(row);
        updateCell(component);
    }

    /** The row of a component, or {@code null} if the layout decides. */
    public @Nullable Integer getRow(Component component) {
        return cell(component).row;
    }

    /**
     * Sets how components are aligned horizontally inside their cells.
     * {@link Alignment#AUTO} uses the default alignment.
     */
    public void setHorizontalComponentAlignment(Alignment alignment,
            Component... components) {
        for (Component component : components) {
            cell(component).horizontalAlignment = Objects
                    .requireNonNull(alignment);
            updateCell(component);
        }
    }

    /** How a component is aligned horizontally; {@code AUTO} if not set. */
    public Alignment getHorizontalComponentAlignment(Component component) {
        return cell(component).horizontalAlignment;
    }

    /**
     * Sets how components are aligned vertically inside their cells.
     * {@link Alignment#AUTO} uses the default alignment.
     */
    public void setVerticalComponentAlignment(Alignment alignment,
            Component... components) {
        for (Component component : components) {
            cell(component).verticalAlignment = Objects
                    .requireNonNull(alignment);
            updateCell(component);
        }
    }

    /** How a component is aligned vertically; {@code AUTO} if not set. */
    public Alignment getVerticalComponentAlignment(Component component) {
        return cell(component).verticalAlignment;
    }

    // Writing the styles

    private void updateColumns() {
        getStyle().set("grid-template-columns", columnTemplate());
    }

    /** The {@code grid-template-columns} value for the current settings. */
    String columnTemplate() {
        if (minimumColumnWidth != null) {
            String min = "min(100%, " + minimumColumnWidth + ")";
            if (columns != null) {
                // Never more than `columns`: each column is at least the
                // width that `columns` columns and their gaps would leave.
                String gap = columnSpacing != null ? columnSpacing
                        : spacing != null ? spacing : DEFAULT_SPACING;
                min = "max(" + min + ", (100% - " + (columns - 1) + " * " + gap
                        + ") / " + columns + ")";
            }
            return "repeat(auto-fill, minmax(" + min + ", 1fr))";
        }
        int count = columns == null ? 1 : columns;
        return IntStream.range(0, count).mapToObj(this::columnTrack)
                .collect(Collectors.joining(" "));
    }

    private String columnTrack(int column) {
        String width = columnWidths.get(column);
        if (width != null) {
            return width;
        }
        double flexGrow = getColumnFlexGrow(column);
        // minmax(0, …) keeps the columns equal when content is wider.
        return flexGrow == 0 ? "auto" : "minmax(0, " + fr(flexGrow) + ")";
    }

    private void updateRows() {
        int count = Math.max(
                rowHeights.isEmpty() ? 0 : rowHeights.lastKey() + 1,
                rowFlexGrows.isEmpty() ? 0 : rowFlexGrows.lastKey() + 1);
        String autoRow = minimumRowHeight == null ? "auto"
                : "minmax(" + minimumRowHeight + ", auto)";
        set(getStyle(), "grid-template-rows",
                count == 0 ? null
                        : IntStream.range(0, count)
                                .mapToObj(row -> rowTrack(row, autoRow))
                                .collect(Collectors.joining(" ")));
        set(getStyle(), "grid-auto-rows",
                minimumRowHeight == null ? null : autoRow);
    }

    private String rowTrack(int row, String autoRow) {
        String height = rowHeights.get(row);
        if (height != null) {
            return height;
        }
        double flexGrow = getRowFlexGrow(row);
        if (flexGrow == 0) {
            return autoRow;
        }
        return minimumRowHeight == null ? fr(flexGrow)
                : "minmax(" + minimumRowHeight + ", " + fr(flexGrow) + ")";
    }

    private void updateSpacing() {
        String base = spacing != null ? spacing : DEFAULT_SPACING;
        getStyle().set("column-gap",
                columnSpacing != null ? columnSpacing : base);
        getStyle().set("row-gap", rowSpacing != null ? rowSpacing : base);
    }

    private void updateCell(Component component) {
        Cell cell = cell(component);
        Style style = component.getStyle();
        // Longhands only: a shorthand would overlap them, and Flow does not
        // keep the order of style changes made in one round trip.
        if (cell.colspanFull) {
            style.set("grid-column-start", "1");
            style.set("grid-column-end", "-1");
        } else {
            set(style, "grid-column-start", cell.column == null ? null
                    : Integer.toString(cell.column + 1));
            set(style, "grid-column-end",
                    cell.colspan == 1 ? null : "span " + cell.colspan);
        }
        set(style, "grid-row-start",
                cell.row == null ? null : Integer.toString(cell.row + 1));
        set(style, "grid-row-end",
                cell.rowspan == 1 ? null : "span " + cell.rowspan);
        set(style, "justify-self", css(cell.horizontalAlignment));
        set(style, "align-self", css(cell.verticalAlignment));
    }

    private static Cell cell(Component component) {
        Cell cell = ComponentUtil.getData(component, Cell.class);
        if (cell == null) {
            cell = new Cell();
            ComponentUtil.setData(component, Cell.class, cell);
        }
        return cell;
    }

    private static @Nullable String css(Alignment alignment) {
        return switch (alignment) {
        case AUTO -> null;
        default -> alignment.name().toLowerCase(Locale.ROOT);
        };
    }

    private static String css(float value, Unit unit) {
        return (value == Math.rint(value) ? Long.toString((long) value)
                : Float.toString(value)) + unit.getSymbol();
    }

    private static String fr(double flexGrow) {
        return (flexGrow == Math.rint(flexGrow) ? Long.toString((long) flexGrow)
                : Double.toString(flexGrow)) + "fr";
    }

    private static <V> void put(Map<Integer, V> map, int index,
            @Nullable V value) {
        if (value == null) {
            map.remove(index);
        } else {
            map.put(index, value);
        }
    }

    private static int checkIndex(int index) {
        if (index < 0) {
            throw new IllegalArgumentException(
                    "columns and rows count from 0, was " + index);
        }
        return index;
    }

    private static int checkSpan(int span) {
        if (span < 1) {
            throw new IllegalArgumentException(
                    "a component spans at least 1 cell, was " + span);
        }
        return span;
    }

    private static double checkFlexGrow(double flexGrow) {
        if (!(flexGrow >= 0) || Double.isInfinite(flexGrow)) {
            throw new IllegalArgumentException(
                    "flex grow must be a finite number ≥ 0, was " + flexGrow);
        }
        return flexGrow;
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
