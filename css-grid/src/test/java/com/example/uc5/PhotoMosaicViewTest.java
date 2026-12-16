package com.example.uc5;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.vaadin.firitin.components.cssgrid.CssGrid.AutoFlow;
import org.vaadin.firitin.components.cssgrid.CssGrid.GridCell;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
@ViewPackages(classes = PhotoMosaicView.class)
class PhotoMosaicViewTest extends SpringBrowserlessTest {

    @Test
    void densePackingIsSwitchedByTheCheckbox() {
        PhotoMosaicView view = navigate(PhotoMosaicView.class);
        assertEquals("UC5 — Filling holes in a mosaic",
                findInView(H1.class).single().getText());
        Component first = view.mosaic().getChildren().findFirst().orElseThrow();
        GridCell cell = view.mosaic().getCell(first);
        assertEquals("span 2", cell.getColumnEnd());
        assertEquals("span 2", cell.getRowEnd());

        Checkbox dense = findInView(Checkbox.class).single();
        test(dense).click();
        assertEquals(AutoFlow.ROW_DENSE, view.mosaic().getAutoFlow());

        test(dense).click();
        assertNull(view.mosaic().getAutoFlow());
    }
}
