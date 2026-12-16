package com.example.uc7;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.vaadin.firitin.components.cssgrid.CssGrid.GridCell;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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
                GridCell cell = banner.grid().getCell(item);
                assertEquals("1", cell.getColumnStart());
                assertNull(cell.getColumnEnd(), "one column");
                assertEquals("1", cell.getRowStart());
                assertNull(cell.getRowEnd(), "one row");
            });
            assertAlignment(banner.caption(), "end", null);
            assertAlignment(banner.badge(), "start", "end");
        });
    }

    @SuppressWarnings("unchecked")
    @Test
    void captionAtTheTopMovesTheBadgeToTheBottom() {
        CaptionOverlayView view = navigate(CaptionOverlayView.class);

        test(findInView(RadioButtonGroup.class).single()).selectItem("Top");

        view.banners().forEach(banner -> {
            assertAlignment(banner.caption(), "start", null);
            assertAlignment(banner.badge(), "end", "end");
        });
    }

    private static void assertAlignment(Component item, String alignSelf,
            @Nullable String justifySelf) {
        assertEquals(alignSelf, item.getStyle().get("align-self"));
        assertEquals(justifySelf, item.getStyle().get("justify-self"));
    }
}
