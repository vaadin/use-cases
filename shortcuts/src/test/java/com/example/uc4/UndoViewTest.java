package com.example.uc4;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import static com.example.ShortcutTestSupport.fireShortcutOn;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = UndoView.class)
class UndoViewTest extends SpringBrowserlessTest {

    @Test
    void ctrlZOnThePageUndoesTheLastTag() {
        navigate(UndoView.class);
        addTags("Add red", "Add blue");

        fireShortcut(Key.KEY_Z, KeyModifier.CONTROL);

        assertEquals(List.of("red"), tags());
        fireShortcut(Key.KEY_Z, KeyModifier.META);
        assertEquals(List.of(), tags());
    }

    @Test
    @SuppressWarnings("unchecked")
    void boardScopeOnlyUndoesForKeysInsideTheBoard() {
        navigate(UndoView.class);
        test(find(RadioButtonGroup.class).single())
                .selectItem("The tag board only");
        addTags("Add red", "Add blue");

        fireShortcut(Key.KEY_Z, KeyModifier.CONTROL);
        assertEquals(List.of("red", "blue"), tags());

        fireShortcutOn(find(Div.class).withClassName("uc4-board").single(),
                Key.KEY_Z, KeyModifier.CONTROL);
        assertEquals(List.of("red"), tags());
    }

    private void addTags(String... buttons) {
        for (String button : buttons) {
            test(find(Button.class).withText(button).single()).click();
        }
    }

    private List<String> tags() {
        return find(Span.class).withClassName("uc4-tag").all().stream()
                .map(Span::getText).toList();
    }
}
