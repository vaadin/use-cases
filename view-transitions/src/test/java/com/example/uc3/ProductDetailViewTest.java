package com.example.uc3;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.BrowserlessTestConfig;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.NativeButton;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@BrowserlessTestConfig(featureFlags = "viewTransitions")
@ViewPackages(classes = ProductDetailView.class)
class ProductDetailViewTest extends SpringBrowserlessTest {

    @Test
    void openingACardShowsItsDetailsUnderTheCardsNames() {
        navigate(ProductDetailView.class);
        assertEquals("UC3 — Expand a card",
                findInView(H1.class).single().getText());
        assertTrue(visible("uc3-catalogue"));
        assertFalse(visible("uc3-detail"));
        takeTransitionRequest();

        test(card("Sleeping bag")).click();

        assertTrue(takeTransitionRequest());
        assertFalse(visible("uc3-catalogue"));
        assertTrue(visible("uc3-detail"));
        H2 heading = find(H2.class).withText("Sleeping bag").single();
        assertEquals("uc3-name-3",
                heading.getStyle().get("view-transition-name"));
        assertEquals(List.of("uc3-picture-3"), pictureNames());
    }

    @Test
    void closingTheDetailsShowsTheCatalogueAgain() {
        navigate(ProductDetailView.class);
        test(card("Camp stove")).click();
        takeTransitionRequest();

        test(find(Button.class).withText("Back to the catalogue").single())
                .click();

        assertTrue(takeTransitionRequest());
        assertTrue(visible("uc3-catalogue"));
        assertFalse(visible("uc3-detail"));
        // The hidden panel's picture does not count, so no name is shown twice
        assertEquals(List.of("uc3-picture-1", "uc3-picture-2", "uc3-picture-3",
                "uc3-picture-4"), pictureNames());
    }

    private NativeButton card(String name) {
        return find(NativeButton.class).withClassName("uc3-card").withCondition(
                card -> card.getElement().getTextRecursively().contains(name))
                .single();
    }

    private boolean visible(String className) {
        // find() only matches visible components
        return !find(Div.class).withClassName(className).all().isEmpty();
    }

    private List<String> pictureNames() {
        return find(Div.class).withClassName("uc3-picture").all().stream()
                .map(p -> p.getStyle().get("view-transition-name")).toList();
    }
}
