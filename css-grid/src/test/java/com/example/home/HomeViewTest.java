package com.example.home;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.router.RouterLink;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(packages = "com.example")
class HomeViewTest extends SpringBrowserlessTest {

    @Test
    void everyUseCaseHasACardInItsGroup() {
        navigate(HomeView.class);

        assertEquals(
                List.of("Tiles and cards", "Page structure", "Exact positions"),
                findInView(H2.class).all().stream().map(H2::getText).toList());
        assertEquals(List.of("Dashboard tiles", "Cards that fill the row",
                "Filling holes in a mosaic", "Page regions by width",
                "Full-width images in an article", "Week calendar",
                "Labels aligned across cards", "Caption over a picture"),
                findInView(Card.class).all().stream().map(Card::getTitleAsText)
                        .toList());
        assertEquals(
                List.of("uc1", "uc2", "uc5", "uc3", "uc8", "uc4", "uc6", "uc7"),
                findInView(RouterLink.class).all().stream()
                        .map(RouterLink::getHref).toList());
    }
}
