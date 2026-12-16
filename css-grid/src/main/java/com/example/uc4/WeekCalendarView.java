package com.example.uc4;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.jspecify.annotations.Nullable;
import org.vaadin.firitin.components.cssgrid.CssGrid;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dnd.DragSource;
import com.vaadin.flow.component.dnd.DropEffect;
import com.vaadin.flow.component.dnd.DropTarget;
import com.vaadin.flow.component.dnd.EffectAllowed;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC4 — Week calendar.
 * <p>
 * A work week from 08:00 to 18:00. Each day is a column and each half hour is a
 * row, so a meeting is placed by its day and spans one row per half hour it
 * lasts. The server computes the column and rows from the meeting's time; the
 * browser does the layout.
 * <p>
 * Meetings can be dragged to another day or time. Every slot is an empty drop
 * target in its own cell, so a drop knows its day and time without any pixel
 * math. The meeting keeps the point where it was grabbed: grabbed by its second
 * half hour, it starts one slot above the slot it is dropped on.
 */
@Route(value = "uc4", layout = MainLayout.class)
@PageTitle("UC4 — Week calendar")
@UseCaseDescription("Placing meetings in a week calendar by day and time, and moving them by drag and drop")
@Menu(order = 4, title = "UC4 — Week calendar")
@StyleSheet("uc4.css")
public class WeekCalendarView extends VerticalLayout {

    record Meeting(String title, DayOfWeek day, LocalTime start,
            Duration length) {

        LocalTime end() {
            return start.plus(length);
        }

        boolean overlaps(Meeting other) {
            return day == other.day && start.isBefore(other.end())
                    && other.start.isBefore(end());
        }
    }

    static final LocalTime DAY_START = LocalTime.of(8, 0);
    static final LocalTime DAY_END = LocalTime.of(18, 0);
    private static final int SLOT_MINUTES = 30;
    private static final int SLOTS = (int) Duration.between(DAY_START, DAY_END)
            .toMinutes() / SLOT_MINUTES;
    private static final List<DayOfWeek> DAYS = List.of(DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY);

    private final CssGrid calendar = new CssGrid();
    private final Map<Div, Meeting> meetings = new LinkedHashMap<>();
    private final List<Div> slots = new ArrayList<>();

    public WeekCalendarView() {
        addClassName("uc4-view");
        add(new H1("UC4 — Week calendar"));
        add(new Paragraph("Every day is a column and every half hour is a "
                + "row. A meeting starts at the row of its start time and "
                + "spans one row per half hour. Add a meeting and see where "
                + "it lands, or drag a meeting to another day or time."));

        TextField title = new TextField("Title");
        title.setValue("Design review");
        Select<DayOfWeek> day = new Select<>();
        day.setLabel("Day");
        day.setItems(DAYS);
        day.setItemLabelGenerator(WeekCalendarView::dayName);
        day.setValue(DayOfWeek.WEDNESDAY);
        Select<LocalTime> start = new Select<>();
        start.setLabel("Start");
        start.setItems(Stream.iterate(DAY_START, t -> t.isBefore(DAY_END),
                t -> t.plusMinutes(SLOT_MINUTES)).toList());
        start.setValue(LocalTime.of(10, 0));
        Select<Duration> length = new Select<>();
        length.setLabel("Length");
        length.setItems(Duration.ofMinutes(30), Duration.ofHours(1),
                Duration.ofMinutes(90), Duration.ofHours(2));
        length.setItemLabelGenerator(d -> d.toMinutes() + " min");
        length.setValue(Duration.ofHours(1));
        Button add = new Button("Add meeting",
                e -> addMeeting(new Meeting(
                        title.getValue().isBlank() ? "Meeting"
                                : title.getValue(),
                        day.getValue(), start.getValue(), length.getValue())));
        add.addThemeVariants(ButtonVariant.PRIMARY);
        HorizontalLayout form = new HorizontalLayout(title, day, start, length,
                add);
        form.setWrap(true);
        form.setAlignItems(FlexComponent.Alignment.END);

        calendar.addClassName("uc4-calendar");
        calendar.setWidthFull();
        // tag::tracks[]
        calendar.setTemplateColumns("3.5rem",
                "repeat(" + DAYS.size() + ", minmax(0, 1fr))");
        calendar.setTemplateRows("auto", "repeat(" + SLOTS + ", 1.5rem)");
        calendar.setColumnGap("0.25rem");
        calendar.setRowGap("0");
        // end::tracks[]
        for (DayOfWeek d : DAYS) {
            Span header = new Span(dayName(d));
            header.addClassName("uc4-day");
            put(header, column(d), 1, 1);
        }
        for (LocalTime hour = DAY_START; hour
                .isBefore(DAY_END); hour = hour.plusHours(1)) {
            Span label = new Span(hour.toString());
            label.addClassName("uc4-hour-label");
            put(label, 1, row(hour), 2);
            Div line = new Div();
            line.addClassName("uc4-hour-line");
            calendar.add(line).withColumns(column(DAYS.get(0)), -1)
                    .withRows(row(hour), row(hour) + 2);
        }
        // The drop targets go in before the meetings, so the meetings are
        // painted on top of them.
        for (DayOfWeek d : DAYS) {
            for (LocalTime time = DAY_START; time
                    .isBefore(DAY_END); time = time.plusMinutes(SLOT_MINUTES)) {
                addSlot(d, time);
            }
        }
        // Measure one slot, so a drop can tell how far down the meeting was
        // grabbed.
        slots.getFirst().getElement().sizeSignal();
        addMeeting(new Meeting("Standup", DayOfWeek.MONDAY, LocalTime.of(9, 0),
                Duration.ofMinutes(30)));
        addMeeting(new Meeting("Planning", DayOfWeek.TUESDAY,
                LocalTime.of(13, 0), Duration.ofHours(2)));
        addMeeting(new Meeting("1:1", DayOfWeek.THURSDAY, LocalTime.of(11, 0),
                Duration.ofHours(1)));

        Div scroller = new Div(calendar);
        scroller.addClassName("uc4-scroller");
        add(form, scroller);
        add(new BuiltWith("cells by column and row",
                "CSS grid · Viritin CssGrid")
                .point("Column 1 holds the times, then one column per day; row 1 holds the day names, then one row of 1.5rem per half hour. Grid lines count from 1, as in CSS.")
                .point("Fixed items get add(item).withColumns(start, end).withRows(start, end). A meeting moves, so its grid-column and grid-row styles are set directly: a GridCell is only returned by add() (API-GAPS.md #8).")
                .point("The hour lines are items too: they span all day columns and sit behind the meetings, which are added later.")
                .point("Every half hour of every day is an empty drop target in its own cell, so a drop already knows its day and time. Moving a meeting is just a new placement.")
                .point("The meeting keeps the spot where it was grabbed: the drag start offset, divided by the measured height of a slot, says how many slots to move it up.")
                .java("uc4/WeekCalendarView", "tracks")
                .java("uc4/WeekCalendarView", "place")
                .java("uc4/WeekCalendarView", "drag"));
    }

    // tag::place[]
    void addMeeting(Meeting meeting) {
        if (!fits(meeting, null)) {
            return;
        }
        Div block = new Div();
        block.addClassName("uc4-meeting");
        calendar.add(block);
        place(block, meeting);
        makeDraggable(block);
    }

    private void place(Div block, Meeting meeting) {
        meetings.put(block, meeting);
        block.setText(meeting.title() + " · " + meeting.start() + "–"
                + meeting.end());
        // A GridCell is only returned by add(), so moving a meeting sets the
        // same styles that withColumns and withRows write.
        int column = column(meeting.day());
        block.getStyle().set("grid-column", column + " / " + (column + 1));
        block.getStyle().set("grid-row",
                row(meeting.start()) + " / " + row(meeting.end()));
    }

    private void put(Component component, int column, int row, int rowspan) {
        // withColumn(int) does nothing, so a single column is a range too.
        calendar.add(component).withColumns(column, column + 1).withRows(row,
                row + rowspan);
    }

    /**
     * Whether the meeting ends by {@link #DAY_END} and overlaps no meeting
     * other than the one shown by {@code ignored}. Shows a notification when it
     * does not.
     */
    private boolean fits(Meeting meeting, @Nullable Div ignored) {
        if (meeting.end().isAfter(DAY_END)) {
            Notification.show(meeting.title() + " would end after " + DAY_END
                    + ". Pick an earlier start.");
            return false;
        }
        boolean overlaps = meetings.entrySet().stream()
                .filter(other -> other.getKey() != ignored)
                .anyMatch(other -> meeting.overlaps(other.getValue()));
        if (overlaps) {
            Notification.show("There is already a meeting at that time.");
            return false;
        }
        return true;
    }
    // end::place[]

    // tag::drag[]
    private void makeDraggable(Div block) {
        DragSource<Div> source = DragSource.create(block);
        source.setEffectAllowed(EffectAllowed.MOVE);
        // While a meeting is dragged, the meetings let the pointer through
        // to the slots below them, including the meeting's own old slots.
        source.addDragStartListener(e -> {
            calendar.addClassName("uc4-dragging");
            block.addClassName("uc4-moving");
        });
        source.addDragEndListener(e -> {
            calendar.removeClassName("uc4-dragging");
            block.removeClassName("uc4-moving");
        });
    }

    private void addSlot(DayOfWeek day, LocalTime time) {
        Div slot = new Div();
        slot.addClassName("uc4-slot");
        put(slot, column(day), row(time), 1);
        DropTarget<Div> target = DropTarget.create(slot);
        target.setDropEffect(DropEffect.MOVE);
        target.addDropListener(e -> e.getDragSourceComponent()
                .filter(meetings::containsKey).map(Div.class::cast)
                .ifPresent(block -> moveMeeting(block, day,
                        time.minusMinutes(
                                (long) slotsAbove(e.getDragStartOffsetY())
                                        * SLOT_MINUTES))));
        slots.add(slot);
    }

    /** How many slots of the meeting are above the point it was grabbed. */
    private int slotsAbove(int grabOffsetY) {
        int slotHeight = slots.getFirst().getElement().sizeSignal().peek()
                .height();
        return slotHeight <= 0 ? 0 : Math.max(0, grabOffsetY / slotHeight);
    }

    void moveMeeting(Div block, DayOfWeek day, LocalTime start) {
        Meeting meeting = Objects.requireNonNull(meetings.get(block),
                "not a meeting of this calendar");
        LocalTime latest = DAY_END.minus(meeting.length());
        LocalTime clamped = start.isBefore(DAY_START) ? DAY_START
                : start.isAfter(latest) ? latest : start;
        Meeting moved = new Meeting(meeting.title(), day, clamped,
                meeting.length());
        if (fits(moved, block)) {
            place(block, moved);
        }
    }
    // end::drag[]

    /** The grid line where a day starts: column 1 holds the times. */
    static int column(DayOfWeek day) {
        return DAYS.indexOf(day) + 2;
    }

    /** The grid line where a time starts: row 1 holds the day names. */
    static int row(LocalTime time) {
        return 2 + (int) Duration.between(DAY_START, time).toMinutes()
                / SLOT_MINUTES;
    }

    private static String dayName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }

    // Package-private test seams.
    CssGrid calendar() {
        return calendar;
    }

    Div slot(DayOfWeek day, LocalTime time) {
        return slots
                .get(DAYS.indexOf(day) * SLOTS + row(time) - row(DAY_START));
    }
}
