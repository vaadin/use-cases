package com.example.uc7;

import java.util.List;
import java.util.Optional;

import com.example.views.ShortcutLog;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.textfield.TextField;

import static com.example.ShortcutTestSupport.fireShortcutOn;
import static com.example.ShortcutTestSupport.messages;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = FieldHelpView.class)
class FieldHelpViewTest extends SpringBrowserlessTest {

    @Test
    void f1ShowsHelpForTheFocusedFieldAndKeepsItsValue() {
        navigate(FieldHelpView.class);
        TextField iban = field("IBAN");
        test(iban).setValue("DE89 37");

        fireShortcutOn(iban, Key.F1);

        assertTrue(help().orElseThrow().startsWith("IBAN: "));
        assertEquals("DE89 37", iban.getValue());
    }

    @Test
    void ctrlQuestionMarkShowsHelpAndEscapeHidesIt() {
        navigate(FieldHelpView.class);
        TextField reference = field("Payment reference");

        fireShortcutOn(reference, Key.of("?"), KeyModifier.CONTROL,
                KeyModifier.SHIFT);
        assertTrue(help().orElseThrow().startsWith("Payment reference: "));

        fireShortcutOn(reference, Key.ESCAPE);
        assertEquals(Optional.empty(), help());
    }

    @Test
    void f1OutsideTheFieldsShowsNoHelp() {
        navigate(FieldHelpView.class);

        fireShortcut(Key.F1);

        assertEquals(Optional.empty(), help());
        assertEquals(List.of(), messages(find(ShortcutLog.class).single()));
    }

    private TextField field(String label) {
        return find(TextField.class).withCaption(label).single();
    }

    /** The help text, or empty while the help is hidden. */
    private Optional<String> help() {
        return find(Div.class).withClassName("uc-status").all().stream()
                .map(Div::getText).findFirst();
    }
}
