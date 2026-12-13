package com.example.uc8;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextField;

import static com.example.ShortcutTestSupport.fireShortcutOn;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = FieldTogglesView.class)
class FieldTogglesViewTest extends SpringBrowserlessTest {

    @Test
    void altCAndAltWToggleTheSearchOptionsAndKeepTheQuery() {
        navigate(FieldTogglesView.class);
        TextField search = find(TextField.class).single();
        test(search).setValue("short");
        assertEquals(List.of("Shortcut", "short", "shortcuts", "SHORT"),
                results());

        fireShortcutOn(search, Key.KEY_C, KeyModifier.ALT);
        assertTrue(option("Match case (Alt+C)").getValue());
        assertEquals(List.of("short", "shortcuts"), results());

        fireShortcutOn(search, Key.KEY_W, KeyModifier.ALT);
        assertEquals(List.of("short"), results());
        assertEquals("short", search.getValue());
    }

    @Test
    void pageUpAndPageDownStepTheQuantityByTen() {
        navigate(FieldTogglesView.class);
        IntegerField quantity = find(IntegerField.class).single();
        test(quantity).setValue(7);

        fireShortcutOn(quantity, Key.PAGE_UP);
        assertEquals(17, quantity.getValue());

        fireShortcutOn(quantity, Key.PAGE_DOWN);
        fireShortcutOn(quantity, Key.PAGE_DOWN);
        assertEquals(-3, quantity.getValue());
    }

    private Checkbox option(String label) {
        return find(Checkbox.class).withCaption(label).single();
    }

    private List<String> results() {
        return find(ListItem.class).all().stream().map(ListItem::getText)
                .toList();
    }
}
