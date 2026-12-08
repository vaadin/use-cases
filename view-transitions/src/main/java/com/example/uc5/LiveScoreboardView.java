package com.example.uc5;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;

import com.example.MissingAPI;
import com.example.common.BuiltWith;
import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.TaskScheduler;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.signals.Signal;
import com.vaadin.flow.signals.local.ValueSignal;

/**
 * UC5 — Animate pushed updates.
 * <p>
 * A live scoreboard that a background job updates every few seconds, with no
 * user action. When a team overtakes another, its row slides past instead of
 * the two rows swapping in one frame. The job only writes the new scores to a
 * signal; the effect that redraws the table runs under the session lock before
 * the change is pushed, and it calls {@link UI#enableViewTransition()}. The
 * request flag works for pushed responses the same as for responses to a click.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc5", layout = MainLayout.class)
@PageTitle("UC5 — Animate pushed updates")
@UseCaseDescription("Animating changes that the server pushes without a user action")
@Menu(order = 5, title = "UC5 — Animate pushed updates")
@StyleSheet("uc5.css")
public class LiveScoreboardView extends VerticalLayout {

    record Team(String name, int points) {
    }

    static final List<String> TEAMS = List.of("Harbour Hawks", "Northside Owls",
            "Valley Rovers", "Granite FC", "Lakeside Lions");

    private final ValueSignal<List<Team>> standings = new ValueSignal<>(
            TEAMS.stream().map(name -> new Team(name, 0)).toList());
    private final Div table = new Div();
    private final List<Div> rows = new ArrayList<>();
    private final List<Span> points = new ArrayList<>();

    public LiveScoreboardView(TaskScheduler taskScheduler,
            @Value("${uc5.score-interval:2s}") Duration scoreInterval) {
        add(new H1("UC5 — Animate pushed updates"));
        add(new Paragraph("Just watch: every two seconds a random team "
                + "scores. The server pushes the new standings, and teams "
                + "that move up or down slide to their new place."));

        table.addClassName("uc5-table");
        for (String name : TEAMS) {
            Span score = new Span();
            Div row = new Div(new Span(name), score);
            row.addClassName("uc5-row");
            MissingAPI.setViewTransitionName(row,
                    "uc5-team-" + TEAMS.indexOf(name));
            rows.add(row);
            points.add(score);
        }

        // tag::effect[]
        Signal.effect(this, ctx -> {
            List<Team> ranked = ranked(standings.get());
            if (!ctx.isInitialRun()) {
                // Runs before the pushed response is written, so it is animated
                getUI().ifPresent(UI::enableViewTransition);
            }
            table.removeAll();
            ranked.forEach(team -> {
                int index = TEAMS.indexOf(team.name());
                points.get(index).setText(team.points() + " pts");
                table.add(rows.get(index));
            });
        });
        // end::effect[]

        whenAttached(ui -> {
            ScheduledFuture<?> job = taskScheduler.scheduleAtFixedRate(
                    () -> score(
                            ThreadLocalRandom.current().nextInt(TEAMS.size())),
                    Instant.now().plus(scoreInterval), scoreInterval);
            return () -> job.cancel(false);
        });

        add(table, new BuiltWith("enableViewTransition() in a signal effect")
                .point("A TaskScheduler job writes the new standings to a ValueSignal from a background thread.")
                .point("Signal.effect redraws the table under the session lock. It calls UI.enableViewTransition() on every run but the first, so the pushed response is animated.")
                .point("There is no way to say \"animate this binding\" on the signal itself, so the effect has to know which runs to animate (API-GAPS.md #4).")
                .java("uc5/LiveScoreboardView", "effect").css("uc5.css"));
    }

    /** Gives the team at {@code index} of {@link #TEAMS} a point. */
    void score(int index) {
        String scorer = TEAMS.get(index);
        standings.update(teams -> teams.stream()
                .map(team -> team.name().equals(scorer)
                        ? new Team(team.name(), team.points() + 1)
                        : team)
                .toList());
    }

    static List<Team> ranked(List<Team> teams) {
        return teams.stream()
                .sorted(Comparator.comparingInt(Team::points).reversed()
                        .thenComparing(team -> TEAMS.indexOf(team.name())))
                .toList();
    }
}
