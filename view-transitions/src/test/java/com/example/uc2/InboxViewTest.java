package com.example.uc2;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.BrowserlessTestConfig;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@BrowserlessTestConfig(featureFlags = "viewTransitions")
@ViewPackages(classes = InboxView.class)
class InboxViewTest extends SpringBrowserlessTest {

    @Test
    void receivingAddsTheNewMessageOnTopInsideATransition() {
        navigate(InboxView.class);
        assertEquals("UC2 — Add and remove items",
                findInView(H1.class).single().getText());
        assertEquals(List.of("uc2-message-3", "uc2-message-2", "uc2-message-1"),
                names());
        takeTransitionRequest();

        test(find(Button.class).withText("Receive a message").single()).click();

        assertEquals("uc2-message-4", names().getFirst());
        assertTrue(takeTransitionRequest());
    }

    @Test
    void archivingRemovesTheRowInsideATransition() {
        navigate(InboxView.class);
        takeTransitionRequest();

        // The middle row of three
        test(find(Button.class).withText("Archive").all().get(1)).click();

        assertEquals(List.of("uc2-message-3", "uc2-message-1"), names());
        assertTrue(takeTransitionRequest());
        // find() only matches visible components
        assertTrue(find(Paragraph.class).withClassName("uc2-inbox-zero").all()
                .isEmpty());
    }

    @Test
    void rowsShareOneTransitionClass() {
        navigate(InboxView.class);

        assertEquals(List.of("uc2-message"),
                rows().stream()
                        .map(row -> row.getStyle().get("view-transition-class"))
                        .distinct().toList());
    }

    @Test
    void archivingEveryMessageEmptiesTheInbox() {
        navigate(InboxView.class);

        find(Button.class).withText("Archive").all()
                .forEach(archive -> test(archive).click());

        assertTrue(rows().isEmpty());
        assertEquals("Inbox zero.", find(Paragraph.class)
                .withClassName("uc2-inbox-zero").single().getText());
    }

    private List<Div> rows() {
        return find(Div.class).withClassName("uc2-message").all();
    }

    private List<String> names() {
        return rows().stream()
                .map(row -> row.getStyle().get("view-transition-name"))
                .toList();
    }
}
