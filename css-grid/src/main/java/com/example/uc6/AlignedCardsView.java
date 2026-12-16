package com.example.uc6;

import java.util.ArrayList;
import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;
import org.vaadin.firitin.components.cssgrid.CssGrid;

import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC6 — Labels aligned across cards.
 * <p>
 * Order cards with label/value rows. Each card is a nested grid. With
 * {@code subgrid} the cards take their columns from the outer grid, so the
 * values of all cards start at the same position, set by the longest label of
 * any card. Without it each card sizes its own label column.
 * <p>
 * Each card is a {@code CssGrid} of its own. Its column template is a plain CSS
 * string, so {@code setTemplateColumns("subgrid")} works without a stylesheet.
 * The Vaadin {@code Card} can not be used either: it lays out its content in
 * its shadow DOM, so its content can not take part in the outer grid
 * (API-GAPS.md #5).
 */
@Route(value = "uc6", layout = MainLayout.class)
@PageTitle("UC6 — Labels aligned across cards")
@UseCaseDescription("Lining up labels and values across separate cards")
@Menu(order = 6, title = "UC6 — Labels aligned across cards")
@StyleSheet("uc6.css")
public class AlignedCardsView extends VerticalLayout {

    record Field(String label, String value) {
    }

    record Order(String title, List<Field> fields) {
    }

    private static final List<Order> ORDERS = List.of(
            new Order("Order 1042",
                    List.of(new Field("Customer", "Ana Silva"),
                            new Field("Ship to", "Lisbon"))),
            new Order("Order 1043",
                    List.of(new Field("Customer", "Jon Berg"),
                            new Field("Delivery estimate", "Thursday"))),
            new Order("Order 1044", List.of(new Field("Customer", "Mei Chen"),
                    new Field("Gift message", "Happy birthday!"))));

    private final CssGrid list = new CssGrid();
    private final List<CssGrid> cards = new ArrayList<>();
    private final Checkbox shared = new Checkbox(
            "Share the columns of the outer grid (subgrid)", true);

    public AlignedCardsView() {
        addClassName("uc6-view");
        add(new H1("UC6 — Labels aligned across cards"));
        add(new Paragraph("Each card has its own labels. With subgrid, the "
                + "cards use the columns of the grid around them, so every "
                + "value starts at the same position. Turn it off: each card "
                + "then sizes its own label column, and the values no longer "
                + "line up."));

        list.addClassName("uc6-list");
        // tag::subgrid[]
        list.setTemplateColumns("max-content", "1fr");
        list.setGap("0.75rem");
        for (Order order : ORDERS) {
            CssGrid card = new CssGrid();
            card.addClassName("uc6-card");
            card.setColumnGap("1.5rem");
            card.setRowGap("0.25rem");
            card.add(new H2(order.title())).withColumns(1, -1);
            for (Field field : order.fields()) {
                Span label = new Span(field.label());
                label.addClassName("uc6-label");
                card.add(label, new Span(field.value()));
            }
            list.add(card).withColumns(1, -1);
            cards.add(card);
        }
        shareColumns(true);
        shared.addValueChangeListener(e -> shareColumns(e.getValue()));
        // end::subgrid[]

        add(shared, list);
        add(new BuiltWith("subgrid", "CSS grid · Viritin CssGrid").point(
                "The outer CssGrid has the columns max-content 1fr: the label column is as wide as the longest label.")
                .point("Each card spans all columns with add(card).withColumns(1, -1).")
                .point("Each card is a CssGrid too. setTemplateColumns(\"subgrid\") takes its columns from the outer grid; the template is a plain string, so no stylesheet is needed.")
                .java("uc6/AlignedCardsView", "subgrid"));
    }

    // tag::subgrid[]
    private void shareColumns(boolean shared) {
        cards.forEach(card -> card
                .setTemplateColumns(shared ? "subgrid" : "max-content 1fr"));
    }
    // end::subgrid[]

    // Package-private test seam.
    CssGrid list() {
        return list;
    }
}
