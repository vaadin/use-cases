package com.example.uc4;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;

import com.example.ElementSizeSimulator;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.vaadin.firitin.components.cssgrid.CssGrid.GridCell;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dnd.DragEndEvent;
import com.vaadin.flow.component.dnd.DragStartEvent;
import com.vaadin.flow.component.dnd.DropEvent;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.TextField;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = WeekCalendarView.class)
class WeekCalendarViewTest extends SpringBrowserlessTest {

    @Test
    void addedMeetingSpansItsDayAndTime() {
        WeekCalendarView view = navigate(WeekCalendarView.class);
        assertEquals("UC4 — Week calendar",
                findInView(H1.class).single().getText());

        // The form defaults to Wednesday 10:00 for one hour.
        test(findInView(TextField.class).single()).setValue("Design review");
        test(findInView(Button.class).withText("Add meeting").single()).click();

        Div meeting = meeting("Design review · 10:00–11:00");
        // Lines count from 1. Column 1 holds the times, so Wednesday starts
        // at line 4. Row 1 holds the day names, 08:00 starts at line 2 and
        // each half hour is one row: 10:00 starts at line 6.
        assertEquals("4 · 6 / 8", cell(view, meeting));
        assertEquals(view.calendar(), meeting.getParent().orElseThrow());
    }

    @Test
    void meetingThatOverlapsOrRunsPastTheDayIsRejected() {
        WeekCalendarView view = navigate(WeekCalendarView.class);
        long before = meetingCount();

        // Planning is on Tuesday from 13:00 to 15:00.
        view.addMeeting(new WeekCalendarView.Meeting("Clash", DayOfWeek.TUESDAY,
                LocalTime.of(14, 0), Duration.ofHours(1)));
        view.addMeeting(new WeekCalendarView.Meeting("Late", DayOfWeek.FRIDAY,
                LocalTime.of(17, 30), Duration.ofHours(1)));

        assertEquals(before, meetingCount());
    }

    @Test
    void meetingsThatEndAtTheEndOfTheDayOrRightBeforeAnotherAreAccepted() {
        WeekCalendarView view = navigate(WeekCalendarView.class);

        view.addMeeting(new WeekCalendarView.Meeting("Wrap-up",
                DayOfWeek.FRIDAY, LocalTime.of(17, 0), Duration.ofHours(1)));
        // Planning on Tuesday ends at 15:00.
        view.addMeeting(new WeekCalendarView.Meeting("Retro", DayOfWeek.TUESDAY,
                LocalTime.of(15, 0), Duration.ofHours(1)));

        assertEquals("6 · 20 / 22",
                cell(view, meeting("Wrap-up · 17:00–18:00")));
        assertEquals("3 · 16 / 18", cell(view, meeting("Retro · 15:00–16:00")));
    }

    @Test
    void draggedMeetingMovesToTheSlotItIsDroppedOn() {
        WeekCalendarView view = navigate(WeekCalendarView.class);
        Div standup = meeting("Standup · 09:00–09:30");

        startDrag(standup, 5);
        assertTrue(view.calendar().hasClassName("uc4-dragging"));
        assertTrue(standup.hasClassName("uc4-moving"));
        drop(view.slot(DayOfWeek.WEDNESDAY, LocalTime.of(14, 0)));
        endDrag(standup);

        assertEquals("Standup · 14:00–14:30", standup.getText());
        assertEquals("4 · 14 / 15", cell(view, standup));
        assertFalse(view.calendar().hasClassName("uc4-dragging"));
        assertFalse(standup.hasClassName("uc4-moving"));
    }

    @Test
    void meetingKeepsThePointWhereItWasGrabbed() {
        WeekCalendarView view = navigate(WeekCalendarView.class);
        ElementSizeSimulator.report(
                view.slot(DayOfWeek.MONDAY, WeekCalendarView.DAY_START), 120,
                24);
        Div planning = meeting("Planning · 13:00–15:00");

        // Grabbed 60 px down: in its third half hour of 24 px.
        startDrag(planning, 60);
        drop(view.slot(DayOfWeek.THURSDAY, LocalTime.of(15, 0)));
        assertEquals("Planning · 14:00–16:00", planning.getText());

        // Dropped near the top, it starts at 08:00 instead of before it.
        startDrag(planning, 60);
        drop(view.slot(DayOfWeek.WEDNESDAY, LocalTime.of(8, 30)));
        assertEquals("Planning · 08:00–10:00", planning.getText());

        // Dropped near the bottom, it ends at 18:00 instead of after it.
        startDrag(planning, 0);
        drop(view.slot(DayOfWeek.FRIDAY, LocalTime.of(17, 30)));
        assertEquals("Planning · 16:00–18:00", planning.getText());
        assertEquals("6 · 18 / 22", cell(view, planning));
    }

    @Test
    void meetingCanOverlapItsOldPlaceButNotAnotherMeeting() {
        WeekCalendarView view = navigate(WeekCalendarView.class);
        Div planning = meeting("Planning · 13:00–15:00");

        startDrag(planning, 0);
        drop(view.slot(DayOfWeek.TUESDAY, LocalTime.of(13, 30)));
        assertEquals("Planning · 13:30–15:30", planning.getText());

        // The 1:1 is on Thursday from 11:00 to 12:00.
        startDrag(planning, 0);
        drop(view.slot(DayOfWeek.THURSDAY, LocalTime.of(11, 0)));
        assertEquals("Planning · 13:30–15:30", planning.getText());
    }

    @Test
    void daysAndTimesStartAfterTheHeaderRowAndHourColumn() {
        assertEquals(2, WeekCalendarView.row(WeekCalendarView.DAY_START));
        assertEquals(22, WeekCalendarView.row(WeekCalendarView.DAY_END));
        assertEquals(2, WeekCalendarView.column(DayOfWeek.MONDAY));
        assertEquals(6, WeekCalendarView.column(DayOfWeek.FRIDAY));

        WeekCalendarView view = navigate(WeekCalendarView.class);
        assertPlacement(view, findInView(Span.class).withClassName("uc4-day")
                .withText("Wed").single(), "4", "1 / 2");
        assertPlacement(view, findInView(Span.class)
                .withClassName("uc4-hour-label").withText("08:00").single(),
                "1", "2 / 4");
        assertPlacement(view, findInView(Div.class)
                .withClassName("uc4-hour-line").all().getFirst(), "2 / -1",
                "2 / 4");
    }

    /** Asserts the column and row lines; a single column has no end line. */
    private static void assertPlacement(WeekCalendarView view, Component item,
            String columns, String rows) {
        GridCell cell = view.calendar().getCell(item);
        assertEquals(columns, columns(cell));
        assertEquals(rows, cell.getRowStart() + " / " + cell.getRowEnd());
    }

    /**
     * A meeting's cell as {@code columns · rowStart / rowEnd} lines; a single
     * column has no end line.
     */
    private static String cell(WeekCalendarView view, Div meeting) {
        GridCell cell = view.calendar().getCell(meeting);
        return columns(cell) + " · " + cell.getRowStart() + " / "
                + cell.getRowEnd();
    }

    private static String columns(GridCell cell) {
        return cell.getColumnEnd() == null ? cell.getColumnStart()
                : cell.getColumnStart() + " / " + cell.getColumnEnd();
    }

    private Div meeting(String text) {
        return findInView(Div.class).withClassName("uc4-meeting").withText(text)
                .single();
    }

    private void startDrag(Div meeting, int grabOffsetY) {
        ComponentUtil.fireEvent(meeting,
                new DragStartEvent<>(meeting, true, 0, 0, 0, grabOffsetY));
    }

    private void drop(Div slot) {
        ComponentUtil.fireEvent(slot,
                new DropEvent<>(slot, true, "move", 0, 0, 0, 0));
    }

    private void endDrag(Div meeting) {
        ComponentUtil.fireEvent(meeting,
                new DragEndEvent<>(meeting, true, "move"));
    }

    private long meetingCount() {
        return findInView(Div.class).withClassName("uc4-meeting").all().size();
    }
}
