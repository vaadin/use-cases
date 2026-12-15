package com.example.uc4;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.cssgrid.GridLayout;
import com.example.cssgrid.Placement;
import com.example.cssgrid.Track;
import com.example.views.MainLayout;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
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
 * lasts. The server computes the grid lines from the meeting's time; the
 * browser does the layout.
 */
@Route(value = "uc4", layout = MainLayout.class)
@PageTitle("UC4 — Week calendar")
@UseCaseDescription("Placing meetings in a week calendar by day and time, spanning their duration")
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

    private final GridLayout calendar = new GridLayout();
    private final List<Meeting> meetings = new ArrayList<>();

    public WeekCalendarView() {
        addClassName("uc4-view");
        add(new H1("UC4 — Week calendar"));
        add(new Paragraph("Every day is a column and every half hour is a "
                + "row. A meeting starts at the row of its start time and "
                + "spans one row per half hour. Add a meeting and see where "
                + "it lands."));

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
        calendar.setColumns(Track.rem(3.5), Track.repeat(DAYS.size(),
                Track.minmax(Track.px(0), Track.fr(1))));
        calendar.setRows(Track.auto(), Track.repeat(SLOTS, Track.rem(1.5)));
        // end::tracks[]
        for (DayOfWeek d : DAYS) {
            Span header = new Span(dayName(d));
            header.addClassName("uc4-day");
            calendar.add(header, Placement.cell(column(d), 1));
        }
        for (LocalTime hour = DAY_START; hour
                .isBefore(DAY_END); hour = hour.plusHours(1)) {
            Span label = new Span(hour.toString());
            label.addClassName("uc4-hour-label");
            calendar.add(label,
                    Placement.column(1).withRows(row(hour), row(hour) + 2));
            Div line = new Div();
            line.addClassName("uc4-hour-line");
            calendar.add(line, Placement.columns("2 / -1").withRows(row(hour),
                    row(hour) + 2));
        }
        addMeeting(new Meeting("Standup", DayOfWeek.MONDAY, LocalTime.of(9, 0),
                Duration.ofMinutes(30)));
        addMeeting(new Meeting("Planning", DayOfWeek.TUESDAY,
                LocalTime.of(13, 0), Duration.ofHours(2)));
        addMeeting(new Meeting("1:1", DayOfWeek.THURSDAY, LocalTime.of(11, 0),
                Duration.ofHours(1)));

        Div scroller = new Div(calendar);
        scroller.addClassName("uc4-scroller");
        add(form, scroller);
        add(new BuiltWith("explicit grid lines", "CSS grid · Java API").point(
                "The first column holds the times, then one column per day; the first row holds the day names, then one row per half hour.")
                .point("A meeting gets Placement.column(day).withRows(startLine, endLine), computed from its start time and length.")
                .point("The hour lines are items too: they span all day columns and sit behind the meetings, which are added later.")
                .java("uc4/WeekCalendarView", "tracks")
                .java("uc4/WeekCalendarView", "place"));
    }

    // tag::place[]
    void addMeeting(Meeting meeting) {
        if (meeting.end().isAfter(DAY_END)) {
            Notification.show(meeting.title() + " would end after " + DAY_END
                    + ". Pick an earlier start.");
            return;
        }
        if (meetings.stream().anyMatch(meeting::overlaps)) {
            Notification.show("There is already a meeting at that time.");
            return;
        }
        meetings.add(meeting);
        Div block = new Div(meeting.title() + " · " + meeting.start() + "–"
                + meeting.end());
        block.addClassName("uc4-meeting");
        calendar.add(block, Placement.column(column(meeting.day()))
                .withRows(row(meeting.start()), row(meeting.end())));
    }
    // end::place[]

    /** The grid column of a day: column 1 holds the times. */
    static int column(DayOfWeek day) {
        return DAYS.indexOf(day) + 2;
    }

    /** The grid line at a time: line 1 is above the day names. */
    static int row(LocalTime time) {
        return 2 + (int) Duration.between(DAY_START, time).toMinutes()
                / SLOT_MINUTES;
    }

    private static String dayName(DayOfWeek day) {
        return day.getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }

    // Package-private test seam.
    GridLayout calendar() {
        return calendar;
    }
}
