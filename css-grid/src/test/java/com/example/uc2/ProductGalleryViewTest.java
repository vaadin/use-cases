package com.example.uc2;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.component.select.Select;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = ProductGalleryView.class)
class ProductGalleryViewTest extends SpringBrowserlessTest {

    @Test
    void startsWithThreeCardsThatKeepTheirWidth() {
        ProductGalleryView view = navigate(ProductGalleryView.class);
        assertEquals("UC2 — Cards that fill the row",
                findInView(H1.class).single().getText());

        assertEquals("repeat(auto-fill, minmax(240px, 1fr))",
                view.gallery().getColumns());
        assertEquals(3, view.gallery().getComponentCount());
        assertEquals(
                "grid-template-columns: repeat(auto-fill, minmax(240px, 1fr))",
                findInView(Span.class).withClassName("grid-template").single()
                        .getText());
    }

    @SuppressWarnings("unchecked")
    @Test
    void stretchingAndCardWidthChangeTheColumns() {
        ProductGalleryView view = navigate(ProductGalleryView.class);

        test(findInView(RadioButtonGroup.class).single())
                .selectItem(ProductGalleryView.Fill.STRETCH.label);
        test(findInView(Select.class).single()).selectItem("160 px");

        assertEquals("repeat(auto-fit, minmax(160px, 1fr))",
                view.gallery().getColumns());
        assertEquals(
                "grid-template-columns: repeat(auto-fit, minmax(160px, 1fr))",
                findInView(Span.class).withClassName("grid-template").single()
                        .getText());
    }

    @Test
    void productsCanBeAddedAndRemoved() {
        ProductGalleryView view = navigate(ProductGalleryView.class);

        test(findInView(Button.class).withText("Add a product").single())
                .click();
        assertEquals(4, view.gallery().getComponentCount());

        Button remove = findInView(Button.class).withText("Remove a product")
                .single();
        for (int i = 0; i < 5; i++) {
            test(remove).click();
        }
        assertEquals(1, view.gallery().getComponentCount(),
                "the last product stays");
    }
}
