package com.example.uc6;

import java.util.List;

import com.example.common.BuiltWith;
import com.example.common.UseCaseDescription;
import com.example.cssgrid.GridLayout;
import com.example.cssgrid.Placement;
import com.example.cssgrid.Track;
import com.example.views.MainLayout;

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
 * The cards are plain {@code div}s styled as cards: the Vaadin {@code Card}
 * lays out its content in its shadow DOM, so its content can not take part in
 * the outer grid (API-GAPS.md #5).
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

    private final GridLayout list = new GridLayout();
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
        list.setColumns(Track.maxContent(), Track.fr(1));
        list.setGap("0.75rem");
        for (Order order : ORDERS) {
            GridLayout card = new GridLayout();
            card.addClassName("uc6-card");
            card.add(new H2(order.title()), Placement.allColumns());
            for (Field field : order.fields()) {
                Span label = new Span(field.label());
                label.addClassName("uc6-label");
                card.add(label, new Span(field.value()));
            }
            list.add(card, Placement.allColumns());
        }
        shared.addValueChangeListener(e -> layoutCards());
        layoutCards();
        // end::subgrid[]

        add(shared, list);
        add(new BuiltWith("subgrid", "CSS grid · Java API").point(
                "The outer grid has two columns: max-content for the labels, 1fr for the values.")
                .point("Each card spans both columns with Placement.allColumns() and sets its own columns to Track.subgrid().")
                .point("The longest label of any card now sets the label column of every card.")
                .java("uc6/AlignedCardsView", "subgrid")
                .java("uc6/AlignedCardsView", "layout"));
    }

    // tag::layout[]
    private void layoutCards() {
        list.getChildren().map(GridLayout.class::cast).forEach(card -> {
            if (shared.getValue()) {
                card.setColumns(Track.subgrid());
            } else {
                card.setColumns(Track.maxContent(), Track.fr(1));
            }
        });
    }
    // end::layout[]

    // Package-private test seam.
    GridLayout list() {
        return list;
    }
}
