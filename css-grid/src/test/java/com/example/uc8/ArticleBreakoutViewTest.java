package com.example.uc8;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.vaadin.firitin.components.cssgrid.CssGrid.GridCell;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Pre;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = ArticleBreakoutView.class)
class ArticleBreakoutViewTest extends SpringBrowserlessTest {

    @Test
    void figuresSpanTheRowUntilTurnedOff() {
        ArticleBreakoutView view = navigate(ArticleBreakoutView.class);
        assertEquals("UC8 — Full-width images in an article",
                findInView(H1.class).single().getText());
        assertEquals(2, view.figures().size());
        view.figures().forEach(figure -> assertColumns(view, figure,
                "full-start", "full-end"));

        test(findInView(Checkbox.class).single()).click();

        view.figures().forEach(figure -> assertColumns(view, figure,
                "content-start", "content-end"));
    }

    private static void assertColumns(ArticleBreakoutView view,
            Component figure, String start, String end) {
        GridCell cell = view.article().getCell(figure);
        assertEquals(start, cell.getColumnStart());
        assertEquals(end, cell.getColumnEnd());
    }

    @Test
    void showsTheColumnTemplate() {
        ArticleBreakoutView view = navigate(ArticleBreakoutView.class);
        assertEquals(
                "grid-template-columns: [full-start] minmax(0, 1fr) "
                        + "[content-start] min(36rem, 100% - 2 * 1rem) "
                        + "[content-end] minmax(0, 1fr) [full-end]",
                findInView(Pre.class).withClassName("grid-template").single()
                        .getText());
    }
}
