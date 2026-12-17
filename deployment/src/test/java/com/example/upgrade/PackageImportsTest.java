package com.example.upgrade;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Keeps the stand-in package free of Spring, of the rest of this app and of
 * Vaadin components, so each piece can move to Flow as it is.
 */
class PackageImportsTest {

    private static final Path API = Path
            .of("src/main/java/com/example/upgrade");
    private static final Path NOTIFICATION = API.resolve("notification");

    /**
     * The JDK, Jackson, SLF4J, JSpecify and the flow-server root packages the
     * API needs.
     */
    private static final List<String> API_ALLOWED = List.of("java.", "javax.",
            "tools.jackson.", "org.slf4j.", "org.jspecify.",
            "com.vaadin.flow.function.", "com.vaadin.flow.server.",
            "com.vaadin.flow.shared.", "com.vaadin.flow.signals.",
            "com.vaadin.flow.js.", "com.vaadin.flow.component.page.");
    /** The only types allowed from {@code com.vaadin.flow.component} itself. */
    private static final List<String> API_COMPONENT_TYPES = List.of(
            "com.vaadin.flow.component.UI",
            "com.vaadin.flow.component.ComponentUtil");

    private static final List<String> NOTIFICATION_BANNED = List.of(
            "org.springframework.", "com.vaadin.flow.spring.",
            "com.example.simulation.", "com.example.uc");

    @Test
    void apiImportsOnlyFlowServerAndTheJdk() throws IOException {
        List<Path> files = sources(API);
        assertThat(files).isNotEmpty();

        assertThat(violations(files, PackageImportsTest::allowedInApi))
                .isEmpty();
    }

    @Test
    void notificationImportsNeitherSpringNorTheApp() throws IOException {
        List<Path> files = sources(NOTIFICATION);

        assertThat(violations(files, PackageImportsTest::allowedInNotification))
                .isEmpty();
    }

    /**
     * Public flow-server types only: from {@code com.vaadin.flow.component}
     * itself just {@code UI} and {@code ComponentUtil}, plus its {@code page}
     * sub-package. Nothing from Flow's {@code internal} packages.
     */
    static boolean allowedInApi(String imported) {
        return API_ALLOWED.stream().anyMatch(imported::startsWith)
                || API_COMPONENT_TYPES.stream()
                        .anyMatch(type -> imported.equals(type)
                                || imported.startsWith(type + "."));
    }

    static boolean allowedInNotification(String imported) {
        return NOTIFICATION_BANNED.stream().noneMatch(imported::startsWith);
    }

    private static List<Path> sources(Path directory) throws IOException {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(directory)) {
            return files.filter(f -> f.toString().endsWith(".java")).sorted()
                    .toList();
        }
    }

    private static List<String> violations(List<Path> files,
            Predicate<String> allowed) throws IOException {
        List<String> violations = new ArrayList<>();
        for (Path file : files) {
            for (String line : Files.readAllLines(file)) {
                String trimmed = line.strip();
                if (!trimmed.startsWith("import ")) {
                    continue;
                }
                String imported = trimmed.substring("import ".length())
                        .replaceFirst("^static\\s+", "").replace(";", "")
                        .strip();
                if (!allowed.test(imported)) {
                    violations.add(file.getFileName() + " imports " + imported);
                }
            }
        }
        return violations;
    }
}
