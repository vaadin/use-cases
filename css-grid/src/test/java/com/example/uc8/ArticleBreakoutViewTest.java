package com.example.uc8;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = ArticleBreakoutView.class)
class ArticleBreakoutViewTest extends SpringBrowserlessTest {

    @Test
    void figuresBreakOutUntilTurnedOff() {
        ArticleBreakoutView view = navigate(ArticleBreakoutView.class);
        assertEquals("UC8 — Full-width images in an article",
                findInView(H1.class).single().getText());
        assertEquals(2, view.figures().size());
        view.figures().forEach(figure -> assertEquals("full",
                figure.getStyle().get("grid-column")));
        view.article().getChildren().filter(Paragraph.class::isInstance)
                .forEach(text -> assertEquals("content",
                        text.getStyle().get("grid-column")));

        test(findInView(Checkbox.class).single()).click();

        view.figures().forEach(figure -> assertEquals("content",
                figure.getStyle().get("grid-column")));
    }

    @SuppressWarnings("unchecked")
    @Test
    void typedApiAndCssStringGiveTheSameColumns() {
        ArticleBreakoutView view = navigate(ArticleBreakoutView.class);
        String typed = view.article().getColumns();
        assertEquals(ArticleBreakoutView.CSS_COLUMNS, typed);

        test(findInView(RadioButtonGroup.class).single())
                .selectItem("CSS string");

        assertEquals(typed, view.article().getColumns());
        assertEquals("grid-template-columns: " + typed, findInView(Pre.class)
                .withClassName("grid-template").single().getText());
    }
}
