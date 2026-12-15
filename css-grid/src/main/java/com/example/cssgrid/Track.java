package com.example.cssgrid;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * One entry of a CSS grid track list: a track size, a repeated group of tracks
 * or a set of line names.
 * <p>
 * {@link GridLayout#setColumns(Track...)} and
 * {@link GridLayout#setRows(Track...)} join the entries with spaces, so
 * {@code setColumns(Track.px(200), Track.fr(1))} sets
 * {@code grid-template-columns: 200px 1fr}. {@link #of(String)} takes any CSS
 * the factories do not cover.
 *
 * @param css
 *            the CSS text of the entry
 */
public record Track(String css) implements Serializable {

    private static final Track AUTO = new Track("auto");
    private static final Track MIN_CONTENT = new Track("min-content");
    private static final Track MAX_CONTENT = new Track("max-content");
    private static final Track SUBGRID = new Track("subgrid");

    /** A fixed size in pixels. */
    public static Track px(int pixels) {
        return new Track(pixels + "px");
    }

    /** A fixed size in root font sizes, such as {@code rem(12.5)}. */
    public static Track rem(double rems) {
        return new Track(number(rems) + "rem");
    }

    /** A share of the free space, such as {@code fr(1)}. */
    public static Track fr(double fraction) {
        return new Track(number(fraction) + "fr");
    }

    /** As large as the largest item needs, up to the free space. */
    public static Track auto() {
        return AUTO;
    }

    /** As small as the items can be without overflowing. */
    public static Track minContent() {
        return MIN_CONTENT;
    }

    /** As wide as the items are without wrapping. */
    public static Track maxContent() {
        return MAX_CONTENT;
    }

    /** At least {@code min}, at most {@code max}. */
    public static Track minmax(Track min, Track max) {
        return new Track("minmax(" + min.css + ", " + max.css + ")");
    }

    /** The given tracks, {@code count} times. */
    public static Track repeat(int count, Track... tracks) {
        if (count < 1) {
            throw new IllegalArgumentException(
                    "count must be at least 1, was " + count);
        }
        return new Track("repeat(" + count + ", " + join(tracks) + ")");
    }

    /**
     * As many of the given tracks as fit. Tracks that get no items still take
     * their space, so a short row of items keeps the size it has in a full row.
     */
    public static Track autoFill(Track... tracks) {
        return new Track("repeat(auto-fill, " + join(tracks) + ")");
    }

    /**
     * As many of the given tracks as fit. Tracks that get no items collapse, so
     * a short row of items stretches to the full width.
     */
    public static Track autoFit(Track... tracks) {
        return new Track("repeat(auto-fit, " + join(tracks) + ")");
    }

    /**
     * Names the grid line at this position of the track list, such as
     * {@code lines("content-start")}. A line named {@code <name>-start} and one
     * named {@code <name>-end} let items be placed with
     * {@link Placement#columns(String)} or {@link Placement#rows(String)} using
     * {@code <name>}.
     */
    public static Track lines(String... names) {
        if (names.length == 0) {
            throw new IllegalArgumentException("at least one name is needed");
        }
        return new Track("[" + String.join(" ", names) + "]");
    }

    /**
     * Takes the tracks of the parent grid that the item spans, so the items of
     * a nested {@link GridLayout} line up with the items of the outer one. Use
     * it alone: {@code setColumns(Track.subgrid())}.
     */
    public static Track subgrid() {
        return SUBGRID;
    }

    /** Any CSS track list text, for what the other factories do not cover. */
    public static Track of(String css) {
        return new Track(css);
    }

    static String join(Track... tracks) {
        if (tracks.length == 0) {
            throw new IllegalArgumentException("at least one track is needed");
        }
        return Arrays.stream(tracks).map(Track::css)
                .collect(Collectors.joining(" "));
    }

    private static String number(double value) {
        if (value == Math.rint(value)) {
            return Long.toString((long) value);
        }
        return String.format(Locale.ROOT, "%s", value);
    }
}
