package com.example.uc5;

import java.util.List;

import com.example.MissingAPI;
import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Media;
import com.vaadin.flow.component.html.Media.PlaybackState;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Video;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC5 — Muted, looping background video.
 * <p>
 * A landing page plays a short silent clip behind its headline. Browsers only
 * allow autoplay without a user gesture when the video is muted, and iOS Safari
 * additionally needs {@code playsinline}. The clip is decorative, so it is
 * hidden from assistive technology and has no controls — but moving content
 * that lasts more than five seconds needs a way to pause it (WCAG 2.2.2), so
 * the view adds its own pause button. Its label follows
 * {@link Media#playbackStateSignal()}, so it says "Play background" when the
 * browser blocked the autoplay too. Resuming is bound to the button with
 * {@link Media#onClick(com.vaadin.flow.component.Component)}, so it runs in the
 * browser's own click handler. A select switches between three clips; the new
 * clip only plays after {@code load()}, and keeps the paused state.
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/27158")
@Route(value = "uc5", layout = MainLayout.class)
@PageTitle("UC5 — Background video")
@UseCaseDescription("Autoplaying a muted looping background video with a pause button")
@Menu(order = 5, title = "UC5 — Background video")
@StyleSheet("uc5.css")
public class BackgroundVideoView extends VerticalLayout {

    /**
     * A background clip.
     *
     * @param label
     *            the name shown in the select
     * @param file
     *            the URL of the clip
     */
    record Background(String label, String file) {
    }

    static final List<Background> BACKGROUNDS = List.of(
            new Background("Aurora", "media/background-aurora.mp4"),
            new Background("Sunset", "media/background-sunset.mp4"),
            new Background("Forest", "media/background-forest.mp4"));

    private final Video video = new Video();

    public BackgroundVideoView() {
        addClassName("uc5-view");
        add(new H1("UC5 — Background video"));
        add(new Paragraph("The hero below autoplays a muted clip in a loop. "
                + "It starts without a click because it is muted. Pick "
                + "another background to switch the clip."));

        Select<Background> background = new Select<>();
        background.setLabel("Background");
        background.setItems(BACKGROUNDS);
        background.setItemLabelGenerator(Background::label);
        background.setValue(BACKGROUNDS.get(0));
        background.addValueChangeListener(e -> showBackground(e.getValue()));
        add(background);

        video.addClassName("hero-video");
        video.setAutoplay(true);
        video.setMuted(true);
        video.setLoop(true);
        video.setControlsVisible(false);
        video.setPreload(Media.Preload.AUTO);
        MissingAPI.setPlaysInline(video, true);
        video.getElement().setAttribute("aria-hidden", "true");
        video.addSource(BACKGROUNDS.get(0).file(), "video/mp4");

        Button pause = new Button();
        pause.addClassName("hero-pause");
        pause.addThemeVariants(ButtonVariant.PRIMARY);
        pause.bindText(video.playbackStateSignal()
                .map(state -> state == PlaybackState.PAUSED ? "Play background"
                        : "Pause background"));
        // play() on a playing video does nothing, so the bound play only
        // matters when the clip is paused, and the server pauses it otherwise.
        Media.onClick(pause).play(video);
        pause.addClickListener(e -> {
            boolean pausing = video.playbackStateSignal()
                    .peek() == PlaybackState.PLAYING;
            if (pausing) {
                video.pause();
            }
            // load() starts an autoplay video, so a paused one must lose
            // autoplay to stay paused when the background changes.
            video.setAutoplay(!pausing);
        });

        Div overlay = new Div(new H2("Ship features, not boilerplate"),
                new Paragraph("Build the whole app in Java."), pause);
        overlay.addClassName("hero-overlay");

        Div hero = new Div(video, overlay);
        hero.addClassName("hero");
        add(hero);
    }

    private void showBackground(Background background) {
        video.removeAll();
        video.addSource(background.file(), "video/mp4");
        MissingAPI.load(video);
    }
}
