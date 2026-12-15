package com.example.cssgrid;

import java.io.Serializable;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

/**
 * Where an item sits in a {@link GridLayout}, and how it is aligned in its
 * area.
 * <p>
 * A placement maps to the item's {@code grid-column}, {@code grid-row} and
 * {@code place-self} styles. An area name is written to both
 * {@code grid-column} and {@code grid-row}, so a placement has either an area
 * or a column and row, not both. A {@code null} part is left to the grid: an
 * item without a column is put in the next free column, for example. Placements
 * are immutable; the {@code with…} methods return a new one.
 *
 * @param column
 *            the CSS {@code grid-column} value, or {@code null}
 * @param row
 *            the CSS {@code grid-row} value, or {@code null}
 * @param area
 *            a name from {@link GridLayout#setAreas(String...)}, or
 *            {@code null}; must be {@code null} when {@code column} or
 *            {@code row} is set
 * @param verticalAlignment
 *            the item's vertical alignment in its area, or {@code null} to
 *            stretch it
 * @param horizontalAlignment
 *            the item's horizontal alignment in its area, or {@code null} to
 *            stretch it
 */
public record Placement(@Nullable String column, @Nullable String row,
        @Nullable String area, @Nullable Align verticalAlignment,
        @Nullable Align horizontalAlignment) implements Serializable {

    public Placement {
        if (area != null && (column != null || row != null)) {
            throw new IllegalArgumentException(
                    "a placement has either an area or a column and row");
        }
    }

    /** How an item is aligned in its grid area. */
    public enum Align {
        START, CENTER, END, STRETCH;

        String css() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Leaves every part to the grid. */
    public static Placement auto() {
        return new Placement(null, null, null, null, null);
    }

    /** Puts the item in the named area of the grid's template areas. */
    public static Placement area(String name) {
        return new Placement(null, null, name, null, null);
    }

    /**
     * Makes the item span {@code columns} columns and {@code rows} rows from
     * wherever the grid puts it.
     */
    public static Placement span(int columns, int rows) {
        return new Placement(span(columns), span(rows), null, null, null);
    }

    /** Puts the item in one cell; lines count from 1. */
    public static Placement cell(int column, int row) {
        return new Placement(Integer.toString(column), Integer.toString(row),
                null, null, null);
    }

    /**
     * Puts the item in the column after line {@code line}; lines count from 1.
     */
    public static Placement column(int line) {
        return new Placement(Integer.toString(line), null, null, null, null);
    }

    /** Makes the item span every explicit column of its row. */
    public static Placement allColumns() {
        return new Placement("1 / -1", null, null, null, null);
    }

    /**
     * Puts the item in the given columns, written as a CSS {@code grid-column}
     * value: a line name such as {@code "content"}, or lines such as
     * {@code "2 / 4"}.
     */
    public static Placement columns(String gridColumn) {
        return new Placement(gridColumn, null, null, null, null);
    }

    /**
     * Puts the item in the given rows, written as a CSS {@code grid-row} value.
     */
    public static Placement rows(String gridRow) {
        return new Placement(null, gridRow, null, null, null);
    }

    /**
     * The same placement, covering the rows from line {@code start} to line
     * {@code end}. Lines count from 1; negative lines count back from the last
     * line, so {@code withRows(1, -1)} covers every explicit row.
     */
    public Placement withRows(int start, int end) {
        if (start == 0 || end == 0 || start == end) {
            throw new IllegalArgumentException("rows need two different, "
                    + "non-zero lines, were " + start + " and " + end);
        }
        return new Placement(column, start + " / " + end, area,
                verticalAlignment, horizontalAlignment);
    }

    /** The same placement, with the item aligned in its area. */
    public Placement withAlignment(Align vertical, Align horizontal) {
        return new Placement(column, row, area, vertical, horizontal);
    }

    private static String span(int tracks) {
        if (tracks < 1) {
            throw new IllegalArgumentException(
                    "an item spans at least 1 track, was " + tracks);
        }
        return tracks == 1 ? "auto" : "span " + tracks;
    }
}
