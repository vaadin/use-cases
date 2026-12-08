package com.example.uc5;

import java.util.List;

import com.example.MediaTester;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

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

    @Test
    void clipAutoplaysMutedInALoopWithoutControls() {
        navigate(BackgroundVideoView.class);

        Video video = findInView(Video.class).single();
        assertTrue(video.isAutoplay());
        assertTrue(video.isMuted());
        assertTrue(video.isLoop());
        assertFalse(video.isControlsVisible());
        assertTrue(video.isPlaysInline());
        assertEquals("true", video.getElement().getAttribute("aria-hidden"));
        assertEquals(BackgroundVideoView.BACKGROUNDS.get(0).file(),
                video.getSources().get(0).getSrc());
    }

    @Test
    void pauseButtonTogglesPlayback() {
        navigate(BackgroundVideoView.class);
        Video video = findInView(Video.class).single();
        MediaTester media = new MediaTester(video, getExecutedJavaScript());
        media.fire("play", PlaybackState.PLAYING);
        runPendingSignalsTasks();
        media.takeJavaScript();

        Button button = find(Button.class).withText("Pause background")
                .single();
        button.click();
        List<String> paused = media.takeJavaScript();
        assertEquals(1, paused.size(), "expected pause(): " + paused);
        assertTrue(paused.get(0).contains("this.pause()"), paused.toString());
        assertFalse(video.isAutoplay());

        // The label only changes once the browser confirms the pause.
        media.fire("pause", PlaybackState.PAUSED);
        runPendingSignalsTasks();
        assertEquals("Play background", button.getText());

        button.click();
        List<String> js = media.takeJavaScript();
        assertEquals(1, js.size(), "expected play(): " + js);
        assertTrue(js.get(0).contains("play()"), js.toString());
        assertTrue(video.isAutoplay());

        media.fire("play", PlaybackState.PLAYING);
        runPendingSignalsTasks();
        assertEquals("Pause background", button.getText());
    }

    @Test
    void offersToPlayUntilTheClipPlays() {
        navigate(BackgroundVideoView.class);
        runPendingSignalsTasks();
        // Not reported yet: the click would play, so the label says so.
        assertEquals(1,
                find(Button.class).withText("Play background").all().size());

        // The browser blocked the autoplay.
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
        MediaTester media = new MediaTester(video, getExecutedJavaScript());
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
