package com.example.uc1;

import java.util.List;

import com.example.views.ShortcutLog;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.textfield.TextArea;

import static com.example.ShortcutTestSupport.messages;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = SaveDraftView.class)
class SaveDraftViewTest extends SpringBrowserlessTest {

    @Test
    void ctrlSAndCmdSSaveTheCurrentDraft() {
        navigate(SaveDraftView.class);
        TextArea draft = find(TextArea.class).single();

        test(draft).setValue("First line");
        fireShortcut(Key.KEY_S, KeyModifier.CONTROL);
        assertEquals("First line", find(Pre.class).single().getText());

        test(draft).setValue("First line\nSecond line");
        fireShortcut(Key.KEY_S, KeyModifier.META);
        assertEquals("First line\nSecond line",
                find(Pre.class).single().getText());
        assertEquals(
                List.of("Cmd+S: saved 22 characters",
                        "Ctrl+S: saved 10 characters"),
                messages(find(ShortcutLog.class).single()));
    }

    @Test
    void ctrlShiftSDoesNotSave() {
        navigate(SaveDraftView.class);

        fireShortcut(Key.KEY_S, KeyModifier.CONTROL, KeyModifier.SHIFT);

        assertEquals(List.of(), messages(find(ShortcutLog.class).single()));
    }
}
