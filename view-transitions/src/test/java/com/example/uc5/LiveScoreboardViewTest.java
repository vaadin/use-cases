package com.example.uc5;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ScheduledFuture;

import com.example.home.HomeView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.vaadin.browserless.BrowserlessTestConfig;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@SpringBootTest
@BrowserlessTestConfig(featureFlags = "viewTransitions")
@ViewPackages(classes = { LiveScoreboardView.class, HomeView.class })
class LiveScoreboardViewTest extends SpringBrowserlessTest {

    // Keeps the background job out of the way: the tests score from their own
    // thread, as the job would
    @MockitoBean
    TaskScheduler taskScheduler;

    private final ScheduledFuture<?> job = mock(ScheduledFuture.class);

    @BeforeEach
    void scheduleNothing() {
        doReturn(job).when(taskScheduler).scheduleAtFixedRate(
                any(Runnable.class), any(Instant.class), any(Duration.class));
    }

    @Test
    void firstRenderIsNotAnimated() {
        navigate(LiveScoreboardView.class);

        assertEquals("UC5 — Animate pushed updates",
                findInView(H1.class).single().getText());
        assertEquals(LiveScoreboardView.TEAMS, teams());
        assertFalse(takeTransitionRequest());
    }

    @Test
    void aBackgroundScoreReordersTheTableInsideATransition() {
        LiveScoreboardView view = navigate(LiveScoreboardView.class);
        takeTransitionRequest();

        // Lakeside Lions are last; one point takes them to the top
        view.score(4);

        assertEquals("Lakeside Lions", teams().getFirst());
        assertTrue(find(Div.class).withClassName("uc5-row").first().getElement()
                .getTextRecursively().contains("1 pts"));
        assertTrue(takeTransitionRequest());
    }

    @Test
    void leavingTheViewStopsTheScoringJob() {
        navigate(LiveScoreboardView.class);
        verify(job, never()).cancel(false);

        navigate(HomeView.class);

        verify(job).cancel(false);
    }

    @Test
    void rankedBreaksTiesByTheOriginalOrder() {
        List<LiveScoreboardView.Team> ranked = LiveScoreboardView
                .ranked(List.of(new LiveScoreboardView.Team("Granite FC", 2),
                        new LiveScoreboardView.Team("Valley Rovers", 2),
                        new LiveScoreboardView.Team("Harbour Hawks", 1)));

        assertEquals(List.of("Valley Rovers", "Granite FC", "Harbour Hawks"),
                ranked.stream().map(LiveScoreboardView.Team::name).toList());
    }

    private List<String> teams() {
        return find(Div.class).withClassName("uc5-row").all().stream()
                .map(row -> row.getChildren().findFirst().orElseThrow()
                        .getElement().getText())
                .toList();
    }
}
