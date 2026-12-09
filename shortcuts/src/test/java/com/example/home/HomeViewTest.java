package com.example.home;

import java.util.List;
import java.util.stream.Stream;

import com.example.uc1.SaveDraftView;
import com.example.uc10.ChatComposerView;
import com.example.uc2.SaveFormView;
import com.example.uc3.DialogEditorView;
import com.example.uc4.UndoView;
import com.example.uc5.SingleKeyView;
import com.example.uc6.PanelShortcutsView;
import com.example.uc7.FieldHelpView;
import com.example.uc8.FieldTogglesView;
import com.example.uc9.GridKeysView;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.card.Card;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Section;
import com.vaadin.flow.router.RouterLink;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ViewPackages(classes = { HomeView.class, SaveDraftView.class,
        SaveFormView.class, DialogEditorView.class, UndoView.class,
        SingleKeyView.class, PanelShortcutsView.class, FieldHelpView.class,
        FieldTogglesView.class, GridKeysView.class, ChatComposerView.class })
class HomeViewTest extends SpringBrowserlessTest {

    private record Group(String heading, List<String> links) {
    }

    @Test
    void cardsAreGroupedByWhatTheShortcutActsOn() {
        HomeView home = navigate(HomeView.class);

        List<Group> groups = home
                .getChildren().filter(Section.class::isInstance).map(
                        section -> new Group(
                                find(H2.class).from(section).single().getText(),
                                find(Card.class).from(section).all().stream()
                                        .map(HomeViewTest::linkOf).toList()))
                .toList();

        assertEquals(List.of(
                new Group("Acting on the whole view",
                        List.of("uc1", "uc2", "uc3", "uc4", "uc5", "uc6")),
                new Group("Acting on one field",
                        List.of("uc7", "uc8", "uc9", "uc10"))),
                groups);
    }

    private static String linkOf(Card card) {
        return Stream.of(card.getFooterComponents())
                .filter(RouterLink.class::isInstance)
                .map(link -> ((RouterLink) link).getHref()).findFirst()
                .orElse(null);
    }
}
