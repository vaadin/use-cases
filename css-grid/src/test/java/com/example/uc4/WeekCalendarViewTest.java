package com.example.uc4;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.textfield.TextField;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        // Column 1 holds the times, so Wednesday is column 4. Line 2 is
        // 08:00 and each half hour is one row: 10:00 is line 6.
        assertEquals("4", meeting.getStyle().get("grid-column"));
        assertEquals("6 / 8", meeting.getStyle().get("grid-row"));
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

        assertEquals("20 / 22",
                meeting("Wrap-up · 17:00–18:00").getStyle().get("grid-row"));
        assertEquals("16 / 18",
                meeting("Retro · 15:00–16:00").getStyle().get("grid-row"));
    }

    @Test
    void lastSlotEndsOnTheLastLine() {
        assertEquals(2, WeekCalendarView.row(WeekCalendarView.DAY_START));
        assertEquals(22, WeekCalendarView.row(WeekCalendarView.DAY_END));
        assertEquals(2, WeekCalendarView.column(DayOfWeek.MONDAY));
        assertEquals(6, WeekCalendarView.column(DayOfWeek.FRIDAY));
    }

    private Div meeting(String text) {
        return findInView(Div.class).withClassName("uc4-meeting").withText(text)
                .single();
    }

    private long meetingCount() {
        return findInView(Div.class).withClassName("uc4-meeting").all().size();
    }
}
