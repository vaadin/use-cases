package com.example.uc6;

import java.util.List;

import com.example.uc7.FieldHelpView;
import com.example.views.ShortcutLog;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.textfield.TextArea;

import static com.example.ShortcutTestSupport.fireShortcutOn;
import static com.example.ShortcutTestSupport.messages;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@ViewPackages(classes = { PanelShortcutsView.class, FieldHelpView.class })
class PanelShortcutsViewTest extends SpringBrowserlessTest {

    @Test
    void ctrlEnterDoesWhatThePanelWithTheFocusDoes() {
        navigate(PanelShortcutsView.class);
        List<Div> panels = find(Div.class).withClassName("uc6-panel").all();
        test(find(TextArea.class).single()).setValue("On my way");

        fireShortcutOn(panels.get(0), Key.ENTER, KeyModifier.CONTROL);
        fireShortcutOn(panels.get(1), Key.ENTER, KeyModifier.META);
        fireShortcut(Key.ENTER, KeyModifier.CONTROL);

        assertEquals(
                List.of("Page: added a quick note", "Reply: sent \"On my way\"",
                        "Inbox: archived \"Invoice 1042\""),
                messages(log()));
        assertEquals("", find(TextArea.class).single().getValue());
    }

    @Test
    void shortcutsAreRemovedWhenTheUserNavigatesAway() {
        PanelShortcutsView view = navigate(PanelShortcutsView.class);
        ShortcutLog log = log();

        navigate(FieldHelpView.class);
        fireShortcut(Key.ENTER, KeyModifier.CONTROL);

        assertEquals(List.of(), messages(log));
        assertFalse(view.isAttached());
    }

    private ShortcutLog log() {
        return find(ShortcutLog.class).single();
    }
}
