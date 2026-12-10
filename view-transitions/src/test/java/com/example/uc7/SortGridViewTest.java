package com.example.uc7;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import com.vaadin.browserless.BrowserlessTestConfig;
import com.vaadin.browserless.SpringBrowserlessTest;
import com.vaadin.browserless.ViewPackages;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H1;

import static com.example.ViewTransitionTestSupport.takeTransitionRequest;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@BrowserlessTestConfig(featureFlags = "viewTransitions")
@ViewPackages(classes = SortGridView.class)
class SortGridViewTest extends SpringBrowserlessTest {

    @Test
    @SuppressWarnings("unchecked")
    void sortingTheGridAsksForATransition() {
        navigate(SortGridView.class);
        assertEquals("UC7 — Sort a Grid",
                findInView(H1.class).single().getText());
        Grid<SortGridView.Employee> grid = find(Grid.class).single();
        assertEquals("uc7-grid", grid.getStyle().get("view-transition-name"));
        takeTransitionRequest();

        test(grid).sortByColumn(2);

        assertTrue(takeTransitionRequest());
        assertEquals("Hugo Martin", test(grid).getRow(0).name());
    }
}
