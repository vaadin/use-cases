package com.example.uc7;

import java.time.Duration;
import java.util.Optional;

import com.example.Chapters;
import com.example.Chapters.Chapter;
import com.example.MediaLibrary;
import com.example.MissingAPI;
import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;

import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Media;
import com.vaadin.flow.component.html.Media.PlaybackErrorCode;
import com.vaadin.flow.component.html.Media.PlaybackState;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Video;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.QueryParameters;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.signals.local.ValueSignal;

/**
 * UC7 — Server-driven controls and chapters.
 * <p>
 * A training portal shows a recording with the application's own controls
 * instead of the browser's: play/pause, skip ten seconds back or forward, and a
 * chapter list that jumps to a timestamp. The chapter that is playing is
 * highlighted as the video runs, and the position is shown next to the
 * controls.
 * <p>
 * Play/pause calls
 * {@link Media#play(com.vaadin.flow.function.SerializableConsumer)} or
 * {@link Media#pause()} from its click listener, and its label follows
 * {@link Media#playbackStateSignal()}. A chapter button calls
 * {@link Media#seek(Duration)} and then {@code play}, which reach the browser
 * in the same response, so the video does not play from the old position first.
 * When the browser refuses to start the video, such as Safari after a slow
 * round trip, a notification asks the visitor to press Play again. The
 * component does not report the position or the duration, and cannot skip
 * relative to the current position, so those come from {@link MissingAPI}, with
 * the observed values kept in signals.
 * <p>
 * Jumping to a chapter puts its start time in the URL, such as
 * {@code uc7?t=23}, so a link can point at a chapter; opening it starts the
 * player there.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/27158")
@Route(value = "uc7", layout = MainLayout.class)
@PageTitle("UC7 — Chapters & controls")
@UseCaseDescription("Driving playback and chapter jumps from the server with custom controls")
@Menu(order = 7, title = "UC7 — Chapters & controls")
@StyleSheet("uc7.css")
public class ChapterControlsView extends VerticalLayout
        implements BeforeEnterObserver {

    private final ValueSignal<Double> position = new ValueSignal<>(0.0);
    private final ValueSignal<Double> duration = new ValueSignal<>(0.0);
    private final Video video = new Video();

    public ChapterControlsView() {
        addClassName("uc7-view");
        add(new H1("UC7 — Chapters & controls"));
        add(new Paragraph("The buttons below are Vaadin components, not the "
                + "browser's controls. Playing, pausing, skipping and moving "
                + "to a chapter are done by the server, and the highlighted "
                + "chapter follows the playback position reported by the "
                + "browser."));

        video.setControlsVisible(false);
        video.setPreload(Media.Preload.METADATA);
        video.setWidth("640px");
        video.setMaxWidth("100%");
        video.setAriaLabel("Quarterly product review");
        video.addSource(MediaLibrary.serve("quarterly-review.mp4"),
                "video/mp4");
        MissingAPI.addTimeUpdateListener(video, 500, position::set);
        MissingAPI.addDurationListener(video, duration::set);
        add(video);

        Button playPause = new Button();
        playPause.addThemeVariants(ButtonVariant.PRIMARY);
        playPause.bindText(video.playbackStateSignal().map(
                state -> state == PlaybackState.PLAYING ? "Pause" : "Play"));
        playPause.addClickListener(e -> {
            if (video.playbackStateSignal().peek() == PlaybackState.PLAYING) {
                video.pause();
            } else {
                play();
            }
        });
        Button back = new Button("−10 s", e -> MissingAPI.seekBy(video, -10));
        Button forward = new Button("+10 s", e -> MissingAPI.seekBy(video, 10));
        Span time = new Span();
        time.addClassName("time");
        time.bindText(() -> Chapters.format(position.get()) + " / "
                + Chapters.format(duration.get()));
        HorizontalLayout controls = new HorizontalLayout(back, playPause,
                forward, time);
        controls.setAlignItems(Alignment.CENTER);
        add(controls);

        add(new H2("Chapters"));
        Div chapters = new Div();
        chapters.addClassName("chapters");
        for (int i = 0; i < Chapters.QUARTERLY_REVIEW.size(); i++) {
            int index = i;
            Chapter chapter = Chapters.QUARTERLY_REVIEW.get(i);
            Button button = new Button(
                    Chapters.format(chapter.start()) + " · " + chapter.title(),
                    e -> {
                        jumpTo(chapter);
                        play();
                    });
            button.addClassName("chapter");
            button.bindClassName("current", position
                    .map(seconds -> Chapters.indexAt(seconds) == index));
            chapters.add(button);
        }
        add(chapters);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        event.getLocation().getQueryParameters().getSingleParameter("t")
                .flatMap(ChapterControlsView::parseSeconds)
                .filter(seconds -> !seconds.equals(position.peek()))
                .ifPresent(seconds -> {
                    position.set(seconds);
                    video.seek(Chapters.toDuration(seconds));
                });
    }

    private void play() {
        video.play(error -> Notification
                .show(error.code() == PlaybackErrorCode.NOT_ALLOWED
                        ? "The browser did not let the video start. "
                                + "Press Play again."
                        : "The video cannot be played in this browser."));
    }

    private void jumpTo(Chapter chapter) {
        // Update right away rather than waiting for the next timeupdate.
        position.set((double) chapter.start());
        video.seek(Chapters.toDuration(chapter.start()));
        UI.getCurrent().navigate(ChapterControlsView.class,
                QueryParameters.of("t", String.valueOf(chapter.start())));
    }

    private static Optional<Double> parseSeconds(String value) {
        try {
            double seconds = Double.parseDouble(value);
            return seconds >= 0 && Double.isFinite(seconds)
                    ? Optional.of(seconds)
                    : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}
