package com.example.uc5;

import com.example.MediaTester;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.ExecutedJavaScript;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Media.PlaybackState;
import com.vaadin.flow.component.html.Video;
import com.vaadin.flow.component.select.Select;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = BackgroundVideoView.class)
class BackgroundVideoViewTest extends SpringBrowserlessTest {

    private ExecutedJavaScript executed;

    @BeforeEach
    void captureJavaScript() {
        executed = ExecutedJavaScript.capture();
    }

    @Test
    void clipAutoplaysMutedInALoopWithoutControls() {
        navigate(BackgroundVideoView.class);

        Video video = findInView(Video.class).single();
        assertTrue(video.isAutoplay());
        assertTrue(video.isMuted());
        assertTrue(video.isLoop());
        assertFalse(video.isControlsVisible());
        assertTrue(video.getElement().hasAttribute("playsinline"));
        assertEquals("true", video.getElement().getAttribute("aria-hidden"));
        assertEquals(BackgroundVideoView.BACKGROUNDS.get(0).file(),
                video.getSources().get(0).getSrc());
    }

    @Test
    void pauseButtonTogglesPlayback() {
        navigate(BackgroundVideoView.class);
        Video video = findInView(Video.class).single();
        MediaTester media = new MediaTester(video, executed);
        media.fire("play", PlaybackState.PLAYING);
        runPendingSignalsTasks();
        media.takeJavaScript();

        Button button = find(Button.class).withText("Pause background")
                .single();
        assertTrue(media.isPlayBoundTo(button));
        button.click();
        assertTrue(media.takeJavaScript().stream()
                .anyMatch(js -> js.contains("this.pause()")));
        assertFalse(video.isAutoplay());

        // The label only changes once the browser confirms the pause.
        media.fire("pause", PlaybackState.PAUSED);
        runPendingSignalsTasks();
        assertEquals("Play background", button.getText());

        // Playing is started by the browser on click; the server neither
        // sends play() nor pauses.
        button.click();
        assertTrue(media.takeJavaScript().isEmpty());
        assertTrue(video.isAutoplay());

        media.fire("play", PlaybackState.PLAYING);
        runPendingSignalsTasks();
        assertEquals("Pause background", button.getText());
    }

    @Test
    void blockedAutoplayOffersToPlay() {
        navigate(BackgroundVideoView.class);
        new MediaTester(findInView(Video.class).single())
                .fire("vaadin-report-playback-state", PlaybackState.PAUSED);
        runPendingSignalsTasks();

        assertEquals(1,
                find(Button.class).withText("Play background").all().size());
    }

    @Test
    void selectSwitchesAndReloadsTheClip() {
        navigate(BackgroundVideoView.class);
        Video video = findInView(Video.class).single();
        MediaTester media = new MediaTester(video, executed);
        media.takeJavaScript();

        var sunset = BackgroundVideoView.BACKGROUNDS.get(1);
        select().setValue(sunset);

        assertEquals(1, video.getSources().size());
        assertEquals(sunset.file(), video.getSources().get(0).getSrc());
        assertTrue(media.takeJavaScript().stream()
                .anyMatch(js -> js.contains("load")));
        assertTrue(video.isAutoplay());
    }

    @Test
    void pausedClipStaysPausedWhenTheBackgroundChanges() {
        navigate(BackgroundVideoView.class);
        Video video = findInView(Video.class).single();
        MediaTester media = new MediaTester(video);
        media.fire("play", PlaybackState.PLAYING);
        runPendingSignalsTasks();

        find(Button.class).withText("Pause background").single().click();
        media.fire("pause", PlaybackState.PAUSED);
        runPendingSignalsTasks();
        select().setValue(BackgroundVideoView.BACKGROUNDS.get(2));
        assertFalse(video.isAutoplay());

        find(Button.class).withText("Play background").single().click();
        assertTrue(video.isAutoplay());
    }

    @SuppressWarnings("unchecked")
    private Select<BackgroundVideoView.Background> select() {
        return findInView(Select.class).single();
    }
}
