package com.example.uc5;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = PhotoMosaicView.class)
class PhotoMosaicViewTest extends SpringBrowserlessTest {

    @Test
    void densePackingIsSwitchedByTheCheckbox() {
        PhotoMosaicView view = navigate(PhotoMosaicView.class);
        assertEquals("UC5 — Filling holes in a mosaic",
                findInView(H1.class).single().getText());
        assertEquals("6rem", view.mosaic().getStyle().get("grid-auto-rows"));
        assertEquals("span 2", view.mosaic().getChildren().findFirst()
                .orElseThrow().getStyle().get("grid-row"));

        Checkbox dense = findInView(Checkbox.class).single();
        test(dense).click();
        assertEquals("row dense",
                view.mosaic().getStyle().get("grid-auto-flow"));

        test(dense).click();
        assertEquals("row", view.mosaic().getStyle().get("grid-auto-flow"));
    }
}
