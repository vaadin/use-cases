package com.example;

import org.jspecify.annotations.Nullable;

import com.vaadin.flow.component.Component;

/**
 * Workarounds for API that view transitions need but Flow does not have yet.
 * Each method names the {@code API-GAPS.md} entry it stands in for and how to
 * migrate once the real API exists.
 */
public final class MissingAPI {

    private MissingAPI() {
    }

    /**
     * Gives the component's element a {@code view-transition-name}, so the
     * browser animates it as its own group (moving, resizing, appearing,
     * disappearing) instead of as part of the page-wide cross-fade. Pass
     * {@code null} to take the name away again.
     * <p>
     * A name must be unique in the page while a transition captures it: two
     * elements with the same name make the browser skip the whole transition.
     * <p>
     * Stands in for a typed setter ({@code API-GAPS.md} #5). Replace the calls
     * with that setter once Flow has one.
     *
     * @param component
     *            the component to name
     * @param name
     *            the name, a CSS identifier, or {@code null} to remove it
     */
    public static void setViewTransitionName(Component component,
            @Nullable String name) {
        if (name == null) {
            component.getElement().getStyle().remove("view-transition-name");
        } else {
            component.getElement().getStyle().set("view-transition-name", name);
        }
    }

    /**
     * Gives the component's element a {@code view-transition-class}, so one
     * {@code ::view-transition-*(.name)} rule styles the groups of many named
     * elements at once. The element also needs a {@code view-transition-name}
     * for the class to matter.
     * <p>
     * Stands in for a typed setter ({@code API-GAPS.md} #5). Replace the calls
     * with that setter once Flow has one.
     *
     * @param component
     *            the component to classify
     * @param className
     *            the class, a CSS identifier
     */
    public static void setViewTransitionClass(Component component,
            String className) {
        component.getElement().getStyle().set("view-transition-class",
                className);
    }
}
