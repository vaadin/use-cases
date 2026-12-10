package com.example.uc6;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.BrowserlessTestConfig;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.page.ColorScheme;
import com.vaadin.flow.js.JsCall;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@BrowserlessTestConfig(featureFlags = "viewTransitions")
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
        // A browserless click reports (0, 0), as a keyboard click does
        assertEquals(List.of(List.of("50vw", "50vh")), revealOrigins());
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
        assertTrue(revealOrigins().isEmpty());
    }

    private List<List<Object>> revealOrigins() {
        return getExecutedJavaScript()
                .getCalls(ColorSchemeSwitchView.RootJs.class,
                        js -> js.setRevealOrigin("", ""))
                .stream().map(JsCall::arguments).toList();
    }

    private static ColorScheme.Value colorScheme() {
        return UI.getCurrent().getPage().getExtendedClientDetails()
                .getColorScheme();
    }
}
