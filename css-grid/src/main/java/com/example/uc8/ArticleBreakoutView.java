package com.example.uc8;

import java.util.ArrayList;
import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.cssgrid.GridLayout;
import com.example.cssgrid.Placement;
import com.example.cssgrid.Track;
import com.example.views.MainLayout;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Pre;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.radiobutton.RadioButtonGroup;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC8 — Full-width images in an article.
 * <p>
 * An article keeps its text in a readable column, while figures break out to
 * the full width. The columns have named lines ({@code full-start},
 * {@code content-start}, …), and items are placed by line name. The view
 * defines the same columns twice: once with the typed {@link Track} API and
 * once as a plain CSS string, to show that the typed API can be bypassed where
 * it falls short.
 */
@Route(value = "uc8", layout = MainLayout.class)
@PageTitle("UC8 — Full-width images in an article")
@UseCaseDescription("Letting images in an article break out of the text column to the full width")
@Menu(order = 8, title = "UC8 — Full-width images in an article")
@StyleSheet("uc8.css")
public class ArticleBreakoutView extends VerticalLayout {

    /** How the columns of the article are defined. */
    enum Definition {
        TYPED("Typed Java API"), CSS("CSS string");

        final String label;

        Definition(String label) {
            this.label = label;
        }
    }

    // tag::columns[]
    static final Track[] TYPED_COLUMNS = { Track.lines("full-start"),
            Track.minmax(Track.rem(1), Track.fr(1)),
            Track.lines("content-start"),
            Track.minmax(Track.px(0), Track.rem(36)),
            Track.lines("content-end"), Track.minmax(Track.rem(1), Track.fr(1)),
            Track.lines("full-end") };

    static final String CSS_COLUMNS = "[full-start] minmax(1rem, 1fr) "
            + "[content-start] minmax(0px, 36rem) [content-end] "
            + "minmax(1rem, 1fr) [full-end]";
    // end::columns[]

    private final GridLayout article = new GridLayout();
    private final List<Component> figures = new ArrayList<>();
    private final Pre template = new Pre();

    public ArticleBreakoutView() {
        addClassName("uc8-view");
        add(new H1("UC8 — Full-width images in an article"));
        add(new Paragraph("The text stays in a column that is easy to read, "
                + "and the figures use the full width of the article. Turn "
                + "off the breakout to put the figures back in the text "
                + "column. Switch how the columns are defined: the typed API "
                + "and the CSS string give the same columns."));

        Checkbox breakout = new Checkbox("Figures use the full width", true);
        RadioButtonGroup<Definition> definition = new RadioButtonGroup<>(
                "Columns defined with");
        definition.setItems(Definition.values());
        definition.setItemLabelGenerator(d -> d.label);
        definition.setValue(Definition.TYPED);

        article.addClassName("uc8-article");
        article.setWidthFull();
        // tag::article[]
        article.setColumns(TYPED_COLUMNS);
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
        breakout.addValueChangeListener(
                e -> figures.forEach(figure -> article.setPlacement(figure,
                        Placement.columns(e.getValue() ? "full" : "content"))));
        // end::article[]
        definition.addValueChangeListener(e -> {
            if (e.getValue() == Definition.TYPED) {
                article.setColumns(TYPED_COLUMNS);
            } else {
                article.setColumns(CSS_COLUMNS);
            }
            showTemplate();
        });
        template.addClassName("grid-template");
        showTemplate();

        add(breakout, definition, template, article);
        add(new BuiltWith("named grid lines", "CSS grid · Java API and CSS")
                .point("Track.lines(\"content-start\") names a column line. Lines named content-start and content-end make an area that Placement.columns(\"content\") fills.")
                .point("The outer columns are minmax(1rem, 1fr): at least a margin on a phone, and the rest of the space on a wide screen.")
                .point("setColumns(String) takes the same columns as CSS, for anything the Track factories do not cover.")
                .java("uc8/ArticleBreakoutView", "columns")
                .java("uc8/ArticleBreakoutView", "article"));
    }

    private void addText(Component text) {
        article.add(text, Placement.columns("content"));
    }

    private void addFigure(String pictureClass, String caption) {
        Div picture = new Div();
        picture.addClassNames("uc8-picture", pictureClass);
        Div captionDiv = new Div(caption);
        captionDiv.addClassName("uc8-caption");
        Div figure = new Div(picture, captionDiv);
        figure.addClassName("uc8-figure");
        article.add(figure, Placement.columns("full"));
        figures.add(figure);
    }

    private void showTemplate() {
        template.setText("grid-template-columns: " + article.getColumns());
    }

    // Package-private test seams.
    GridLayout article() {
        return article;
    }

    List<Component> figures() {
        return figures;
    }
}
