package com.example.uc8;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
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
        view.figures().forEach(figure -> assertEquals("1 / -1",
                figure.getStyle().get("grid-column")));
        view.article().getChildren().filter(Paragraph.class::isInstance)
                .forEach(text -> assertEquals("2 / 3",
                        text.getStyle().get("grid-column")));

        test(findInView(Checkbox.class).single()).click();

        view.figures().forEach(figure -> assertEquals("2 / 3",
                figure.getStyle().get("grid-column")));
    }

    @Test
    void showsTheColumnTemplate() {
        ArticleBreakoutView view = navigate(ArticleBreakoutView.class);
        assertEquals(
                "grid-template-columns: minmax(0, 1fr) "
                        + "min(36rem, 100% - 2rem) minmax(0, 1fr)",
                findInView(Pre.class).withClassName("grid-template").single()
                        .getText());
    }
}
