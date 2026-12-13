package com.example.uc2;

import java.util.List;

import com.example.views.ShortcutLog;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.TextField;

import static com.example.ShortcutTestSupport.messages;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = SaveFormView.class)
class SaveFormViewTest extends SpringBrowserlessTest {

    @Test
    void ctrlSOnAnUnchangedFormDoesNothing() {
        navigate(SaveFormView.class);

        fireShortcut(Key.KEY_S, KeyModifier.CONTROL);

        assertFalse(saveButton().isEnabled());
        assertEquals(List.of(), messages(log()));
    }

    @Test
    void cmdSSavesTheChangesAndDisablesSaveAgain() {
        navigate(SaveFormView.class);
        test(find(TextField.class).single()).setValue("Ada");
        test(find(EmailField.class).single()).setValue("ada@example.com");
        assertTrue(saveButton().isEnabled());

        fireShortcut(Key.KEY_S, KeyModifier.META);

        assertEquals("Saved: Ada <ada@example.com>",
                find(Span.class).withClassName("uc-status").single().getText());
        assertFalse(saveButton().isEnabled());
    }

    @Test
    void ctrlSDoesNotSaveAnInvalidEmail() {
        navigate(SaveFormView.class);
        test(find(TextField.class).single()).setValue("Ada");
        test(find(EmailField.class).single()).setValue("not an email");

        fireShortcut(Key.KEY_S, KeyModifier.CONTROL);

        assertEquals(List.of("Not saved: the form has errors"),
                messages(log()));
    }

    private Button saveButton() {
        return find(Button.class).withText("Save").single();
    }

    private ShortcutLog log() {
        return find(ShortcutLog.class).single();
    }
}
