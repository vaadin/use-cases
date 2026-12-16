package com.example.uc7;

import com.example.cssgrid.GridLayout;
import com.example.cssgrid.GridLayout.SelfAlignment;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = CaptionOverlayView.class)
class CaptionOverlayViewTest extends SpringBrowserlessTest {

    @Test
    void pictureCaptionAndBadgeShareOneCell() {
        CaptionOverlayView view = navigate(CaptionOverlayView.class);
        assertEquals("UC7 — Caption over a picture",
                findInView(H1.class).single().getText());

        assertEquals(3, view.banners().size());
        view.banners().forEach(banner -> {
            assertEquals(3, banner.grid().getComponentCount());
            banner.grid().getChildren().forEach(item -> {
                assertEquals("1", item.getStyle().get("grid-column"));
                assertEquals("1", item.getStyle().get("grid-row"));
            });
            assertAlignment(banner.grid(), banner.caption(), SelfAlignment.END,
                    SelfAlignment.AUTO);
            assertAlignment(banner.grid(), banner.badge(), SelfAlignment.START,
                    SelfAlignment.END);
        });
    }

    @SuppressWarnings("unchecked")
    @Test
    void captionAtTheTopMovesTheBadgeToTheBottom() {
        CaptionOverlayView view = navigate(CaptionOverlayView.class);

        test(findInView(RadioButtonGroup.class).single()).selectItem("Top");

        view.banners().forEach(banner -> {
            assertAlignment(banner.grid(), banner.caption(),
                    SelfAlignment.START, SelfAlignment.AUTO);
            assertAlignment(banner.grid(), banner.badge(), SelfAlignment.END,
                    SelfAlignment.END);
        });
    }

    private static void assertAlignment(GridLayout grid, Component item,
            SelfAlignment vertical, SelfAlignment horizontal) {
        assertEquals(vertical, grid.getAlignSelf(item));
        assertEquals(horizontal, grid.getJustifySelf(item));
    }
}
