package com.example.common;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a use-case view that uses an experimental feature, which works only
 * while its feature flag is on. {@link BaseMainLayout} shows a banner above
 * such a view that names the feature and its flag, and links to the feature's
 * more-info page. Remove the annotation when the feature is no longer behind a
 * flag.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface FeatureFlag {

    /**
     * The id of the feature flag, such as {@code viewTransitions}: the key in
     * {@code vaadin-featureflags.properties} without the
     * {@code com.vaadin.experimental.} prefix.
     */
    String value();
}
