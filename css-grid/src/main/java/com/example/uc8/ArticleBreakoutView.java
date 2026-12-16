package com.example.uc8;

import java.util.ArrayList;
import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.vaadin.firitin.components.cssgrid.CssGrid;
import org.vaadin.firitin.components.cssgrid.CssGrid.GridCell;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC8 — Full-width images in an article.
 * <p>
 * An article keeps its text in a readable middle column, while figures break
 * out to the full width. The layout has three columns: the middle one has a
 * fixed width, and the outer two share what is left. Text goes in the middle
 * column by default, and a figure spans the whole row with
 * {@code withFullBleed()}. The column template is shown above the article.
 */
@Route(value = "uc8", layout = MainLayout.class)
@PageTitle("UC8 — Full-width images in an article")
@UseCaseDescription("Letting images in an article break out of the text column to the full width")
@Menu(order = 8, title = "UC8 — Full-width images in an article")
@StyleSheet("uc8.css")
public class ArticleBreakoutView extends VerticalLayout {

    private final CssGrid article = new CssGrid();
    private final List<Component> figures = new ArrayList<>();
    private final Pre template = new Pre();

    public ArticleBreakoutView() {
        addClassName("uc8-view");
        add(new H1("UC8 — Full-width images in an article"));
        add(new Paragraph("The text stays in a column that is easy to read, "
                + "and the figures use the full width of the article. Turn "
                + "off the breakout to put the figures back in the text "
                + "column."));

        Checkbox breakout = new Checkbox("Figures use the full width", true);

        article.addClassName("uc8-article");
        article.setWidthFull();
        // tag::article[]
        // At most 36rem, and at least a 1rem margin on each side on a phone
        article.setBreakoutColumns("36rem", "1rem");
        article.setRowGap("1rem");
        addText(new H2("Working from the harbour"));
        addText(new Paragraph("The old customs house reopened last spring "
                + "as a shared office. Forty desks, a kitchen and a view "
                + "of the ferries."));
        addFigure("uc8-figure-1", "The reading room on the first floor.");
        addText(new Paragraph("Most people come for the light. The windows "
                + "face south, and the desks are set back so that no screen "
                + "gets direct sun."));
        addFigure("uc8-figure-2", "The roof terrace, open from May.");
        addText(new Paragraph("Desks can be booked by the day. A month pass "
                + "includes a locker and two hours of meeting room time."));
        breakout.addValueChangeListener(e -> figures.forEach(figure -> {
            GridCell cell = article.getCell(figure);
            if (e.getValue()) {
                cell.withFullBleed();
            } else {
                cell.withContentColumn();
            }
        }));
        // end::article[]
        template.addClassName("grid-template");
        template.setText(
                "grid-template-columns: " + article.getTemplateColumns());

        add(breakout, template, article);
        add(new BuiltWith("a fixed middle column", "CSS grid · Viritin CssGrid")
                .point("setBreakoutColumns(\"36rem\", \"1rem\") gives a middle column of at most 36rem with named lines; the outer columns share the rest equally.")
                .point("Text needs no placement: CssGrid's stylesheet puts it in the middle column. A figure gets withFullBleed(), so it spans from full-start to full-end, and withContentColumn() moves it back.")
                .point("The line above the article shows the CSS that CssGrid writes.")
                .java("uc8/ArticleBreakoutView", "article"));
    }

    private void addText(Component text) {
        article.add(text);
    }

    private void addFigure(String pictureClass, String caption) {
        Div picture = new Div();
        picture.addClassNames("uc8-picture", pictureClass);
        Div captionDiv = new Div(caption);
        captionDiv.addClassName("uc8-caption");
        Div figure = new Div(picture, captionDiv);
        figure.addClassName("uc8-figure");
        article.add(figure).withFullBleed();
        figures.add(figure);
    }

    // Package-private test seams.
    CssGrid article() {
        return article;
    }

    List<Component> figures() {
        return figures;
    }
}
