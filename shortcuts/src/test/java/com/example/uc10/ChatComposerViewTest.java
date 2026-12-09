package com.example.uc10;

import java.util.List;

import com.example.views.ShortcutLog;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.KeyModifier;
import com.vaadin.flow.component.html.ListItem;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

import static com.example.ShortcutTestSupport.fireShortcutOn;
import static com.example.ShortcutTestSupport.messages;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = ChatComposerView.class)
class ChatComposerViewTest extends SpringBrowserlessTest {

    @Test
    void enterSendsTheMessageAndClearsTheBox() {
        navigate(ChatComposerView.class);
        TextArea message = find(TextArea.class).single();
        test(message).setValue("Hello\nworld");

        fireShortcutOn(message, Key.ENTER);

        assertEquals(List.of("Hello\nworld"), sent());
        assertEquals("", message.getValue());
    }

    @Test
    void shiftEnterDoesNotSend() {
        navigate(ChatComposerView.class);
        TextArea message = find(TextArea.class).single();
        test(message).setValue("Hello");

        fireShortcutOn(message, Key.ENTER, KeyModifier.SHIFT);

        assertEquals(List.of(), sent());
        assertEquals("Hello", message.getValue());
    }

    @Test
    void enterInTheSearchFieldSearchesInsteadOfSending() {
        navigate(ChatComposerView.class);
        TextArea message = find(TextArea.class).single();
        test(message).setValue("Lunch at noon?");
        fireShortcutOn(message, Key.ENTER);
        test(message).setValue("Not lunch");
        TextField search = find(TextField.class).single();
        test(search).setValue("noon");

        fireShortcutOn(search, Key.ENTER);

        assertEquals(List.of("Lunch at noon?"), sent());
        assertEquals("Enter in search: 1 message contains \"noon\"",
                messages(find(ShortcutLog.class).single()).getFirst());
    }

    private List<String> sent() {
        return find(ListItem.class).all().stream().map(ListItem::getText)
                .toList();
    }
}
