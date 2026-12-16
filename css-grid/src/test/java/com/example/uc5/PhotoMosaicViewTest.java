package com.example.uc5;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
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
        Component first = view.mosaic().getChildren().findFirst().orElseThrow();
        assertEquals("span 2", first.getStyle().get("grid-column-start"));
        assertEquals("span 2", first.getStyle().get("grid-row-start"));

        Checkbox dense = findInView(Checkbox.class).single();
        test(dense).click();
        assertEquals("row dense",
                view.mosaic().getStyle().get("grid-auto-flow"));

        test(dense).click();
        assertEquals("row", view.mosaic().getStyle().get("grid-auto-flow"));
    }
}
