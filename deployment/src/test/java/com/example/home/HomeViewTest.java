package com.example.home;

import java.util.List;

import com.example.uc1.NoConfigurationView;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.sidenav.SideNavItem;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = { HomeView.class, NoConfigurationView.class })
class HomeViewTest extends SpringBrowserlessTest {

    @Test
    void cardsListTheUseCasesInMenuOrder() {
        navigate(HomeView.class);

        assertEquals(List.of("UC1: No custom configuration"),
                findInView(Card.class).all().stream()
                        .map(card -> card.getHeaderPrefix().getElement()
                                .getText() + ": " + card.getTitleAsText())
                        .toList());
    }

    @Test
    void navItemsShowTheProblemAsTooltip() {
        navigate(HomeView.class);

        assertEquals(List.of("UC1 — No custom configuration: Telling users "
                + "about an update and reloading the page, with no code in "
                + "the view"),
                find(SideNavItem.class).all().stream()
                        .filter(item -> !"Home".equals(item.getLabel()))
                        .map(item -> item.getLabel() + ": "
                                + item.getTooltip().getText())
                        .toList());
    }
}
