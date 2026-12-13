package com.example.uc5;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.ListItem;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The workaround's key filter runs only in the browser and the browserless test
 * can not simulate it (API-GAPS.md #10), so these tests use Flow's shortcut
 * API, which the checkbox switches to.
 */
@SpringBootTest
@ViewPackages(classes = SingleKeyView.class)
class SingleKeyViewTest extends SpringBrowserlessTest {

    @Test
    void nAddsAnItemWithFlowsShortcutApi() {
        navigate(SingleKeyView.class);
        test(find(Checkbox.class).single()).click();

        fireShortcut(Key.KEY_N);
        fireShortcut(Key.KEY_N);

        assertEquals(List.of("Item 1", "Item 2"), find(ListItem.class).all()
                .stream().map(ListItem::getText).toList());
    }
}
