package com.example.uc3;

import java.util.List;

import com.example.MissingAPI;
import com.example.common.BuiltWith;
import com.example.common.UnreleasedApi;
import com.example.common.UseCaseDescription;
import com.example.views.MainLayout;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/**
 * UC3 — Expand a card into its details.
 * <p>
 * A catalogue shows products as small cards. Clicking one replaces the
 * catalogue with a detail panel, and closing the panel brings the catalogue
 * back. The card's picture and name morph into the panel's larger picture and
 * heading, so the user sees where the panel came from.
 * <p>
 * The browser pairs elements by {@code view-transition-name}, and it reads the
 * names of the old state before the response is applied. The clicked card must
 * therefore carry its name already, so every card gets a unique name up front
 * ({@code API-GAPS.md} #3). The panel's picture takes the same name, and the
 * panel replaces the catalogue in the page, so a name is never on two elements
 * at once. The view swaps the two instead of hiding one with
 * {@code setVisible(false)}: a visibility change is applied before the browser
 * takes its "before" snapshot ({@code API-GAPS.md} #10).
 */
@UnreleasedApi("https://github.com/vaadin/flow/pull/24816")
@Route(value = "uc3", layout = MainLayout.class)
@PageTitle("UC3 — Expand a card")
@UseCaseDescription("Morphing a card into its detail panel and back")
@Menu(order = 3, title = "UC3 — Expand a card")
@StyleSheet("uc3.css")
public class ProductDetailView extends VerticalLayout {

    record Product(int id, String name, String price, String description,
            String color) {
    }

    static final List<Product> PRODUCTS = List.of(
            new Product(1, "Trail backpack", "€ 89",
                    "A 28-litre pack with a rain cover and a hip belt that "
                            + "carries the weight on long days.",
                    "--aura-green"),
            new Product(2, "Camp stove", "€ 54",
                    "Boils a litre of water in under four minutes and folds "
                            + "into its own pot.",
                    "--aura-orange"),
            new Product(3, "Sleeping bag", "€ 129",
                    "Rated down to −5 °C, packs to the size of a loaf of "
                            + "bread.",
                    "--aura-blue"),
            new Product(4, "Head torch", "€ 35",
                    "400 lumens, a red night mode and a battery that lasts "
                            + "a weekend.",
                    "--aura-purple"));

    private final Div catalogue = new Div();
    private final Div detail = new Div();

    public ProductDetailView() {
        add(new H1("UC3 — Expand a card"));
        add(new Paragraph("Click a product. Its picture and name grow into "
                + "the detail panel; \"Back to the catalogue\" shrinks them "
                + "back into the card they came from."));

        catalogue.addClassName("uc3-catalogue");
        PRODUCTS.forEach(product -> catalogue.add(card(product)));
        detail.addClassName("uc3-detail");

        add(catalogue, new BuiltWith(
                "enableViewTransition() + a name shared by two elements")
                .point("Each card's picture and name have a unique view-transition-name, such as uc3-picture-2.")
                .point("The detail panel gives its picture and heading the same names as the card it shows, and replaces the catalogue, so each name is on one element in each state.")
                .point("It swaps the components instead of calling setVisible(false): a visibility change is applied before the browser takes its \"before\" snapshot (API-GAPS.md #10).")
                .point("The browser pairs the old and new element by name and animates position and size between them.")
                .java("uc3/ProductDetailView").css("uc3.css"));
    }

    private Component card(Product product) {
        Div picture = picture(product);
        Span name = new Span(product.name());
        Div card = new Div(picture, name, new Span(product.price()));
        card.addClassName("uc3-card");
        // tag::names[]
        MissingAPI.setViewTransitionName(picture,
                "uc3-picture-" + product.id());
        MissingAPI.setViewTransitionName(name, "uc3-name-" + product.id());
        // end::names[]
        card.getElement().setAttribute("role", "button");
        card.getElement().setAttribute("tabindex", "0");
        card.getElement().setAttribute("aria-label", "Show " + product.name());
        card.addClickListener(e -> open(product));
        card.getElement().addEventListener("keydown", e -> open(product))
                .setFilter("event.key === 'Enter' || event.key === ' '")
                .preventDefault();
        return card;
    }

    private void open(Product product) {
        UI.getCurrent().enableViewTransition();

        Div picture = picture(product);
        H2 name = new H2(product.name());
        // tag::names[]
        // Same names as the card, so the browser morphs one into the other
        MissingAPI.setViewTransitionName(picture,
                "uc3-picture-" + product.id());
        MissingAPI.setViewTransitionName(name, "uc3-name-" + product.id());
        // end::names[]
        Button back = new Button("Back to the catalogue", e -> close());
        detail.removeAll();
        detail.add(picture, name, new Paragraph(product.description()),
                new Span(product.price()), back);
        replace(catalogue, detail);
        back.focus();
    }

    private void close() {
        UI.getCurrent().enableViewTransition();
        // The panel leaves the page with its names as the cards come back
        replace(detail, catalogue);
    }

    private static Div picture(Product product) {
        Div picture = new Div(new Span(product.name().substring(0, 1)));
        picture.addClassName("uc3-picture");
        picture.getStyle().set("--uc3-color", "var(" + product.color() + ")");
        return picture;
    }
}
