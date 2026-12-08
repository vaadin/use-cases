package com.example.uc6;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.page.ColorScheme;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ViewPackages(classes = ColorSchemeSwitchView.class)
class ColorSchemeSwitchViewTest extends SpringBrowserlessTest {

    @Test
    void switchingTheSchemeRevealsItFromTheButton() {
        ColorSchemeSwitchView view = navigate(ColorSchemeSwitchView.class);
        assertEquals("UC6 — Switch the color scheme",
                findInView(H1.class).single().getText());
        takeTransitionRequest();

        test(find(Button.class).withText("Dark").single()).click();

        assertTrue(takeTransitionRequest());
        assertEquals(ColorScheme.Value.DARK, colorScheme());
        assertTrue(view.hasClassName("uc6-reveal"));
    }

    @Test
    void untickingRevealKeepsThePlainCrossFade() {
        ColorSchemeSwitchView view = navigate(ColorSchemeSwitchView.class);
        test(find(Checkbox.class).withCaption("Reveal from the button")
                .single()).click();
        takeTransitionRequest();

        test(find(Button.class).withText("Light").single()).click();

        assertTrue(takeTransitionRequest());
        assertEquals(ColorScheme.Value.LIGHT, colorScheme());
        assertFalse(view.hasClassName("uc6-reveal"));
    }

    private static ColorScheme.Value colorScheme() {
        return UI.getCurrent().getPage().getExtendedClientDetails()
                .getColorScheme();
    }
}
