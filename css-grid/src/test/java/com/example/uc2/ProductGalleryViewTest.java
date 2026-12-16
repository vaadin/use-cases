package com.example.uc2;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Span;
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

        assertEquals("repeat(auto-fill, minmax(min(100%, 240px), 1fr))",
                columns(view));
        assertEquals(3, view.gallery().getComponentCount());
        assertEquals(
                "grid-template-columns: repeat(auto-fill, minmax(min(100%, 240px), 1fr))",
                template());
    }

    @SuppressWarnings("unchecked")
    @Test
    void cardWidthAndMaximumColumnsChangeTheColumns() {
        ProductGalleryView view = navigate(ProductGalleryView.class);

        test(findInView(Select.class).withCaption("Smallest card width")
                .single()).selectItem("160 px");
        test(findInView(Select.class).withCaption("Columns at most").single())
                .selectItem("3");

        assertEquals("repeat(auto-fill, minmax(max(min(100%, 160px), "
                + "(100% - 2 * var(--viritin-cssgrid-column-gap, 0px)) / 3), "
                + "1fr))", columns(view));
        assertEquals("1rem",
                view.gallery().getStyle().get("--viritin-cssgrid-column-gap"),
                "the maximum subtracts the gap set with setGap");
        assertEquals("grid-template-columns: " + columns(view), template(),
                "the line shows the CSS CssGrid wrote");
    }

    private static String columns(ProductGalleryView view) {
        return view.gallery().getTemplateColumns();
    }

    private String template() {
        return findInView(Span.class).withClassName("grid-template").single()
                .getText();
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
