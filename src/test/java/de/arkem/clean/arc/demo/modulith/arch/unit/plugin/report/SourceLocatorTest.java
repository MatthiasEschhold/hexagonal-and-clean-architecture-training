package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SourceLocatorTest {

    @TempDir
    Path baseDir;

    @BeforeEach
    void createSources() throws IOException {
        Files.createDirectories(baseDir.resolve("src/main/java/a/b"));
        Files.createDirectories(baseDir.resolve("src/test/java/a/b"));
        Files.writeString(baseDir.resolve("src/main/java/a/b/Outer.java"), "class Outer {}");
        Files.writeString(baseDir.resolve("src/test/java/a/b/OnlyTest.java"), "class OnlyTest {}");
    }

    private SourceLocator locator(boolean absolute) {
        return new SourceLocator(baseDir, List.of("src/main/java", "src/test/java"), absolute);
    }

    @Test
    void finds_main_and_test_sources() {
        assertThat(locator(false).find("a.b.Outer")).contains(baseDir.resolve("src/main/java/a/b/Outer.java"));
        assertThat(locator(false).find("a.b.OnlyTest")).contains(baseDir.resolve("src/test/java/a/b/OnlyTest.java"));
    }

    @Test
    void maps_inner_classes_to_the_outer_class_file() {
        assertThat(locator(false).find("a.b.Outer$Inner")).contains(baseDir.resolve("src/main/java/a/b/Outer.java"));
    }

    @Test
    void returns_empty_for_unknown_classes() {
        assertThat(locator(false).find("a.b.Missing")).isEmpty();
        assertThat(locator(false).displayPath("a.b.Missing")).isEmpty();
    }

    @Test
    void display_path_is_relative_or_absolute() {
        assertThat(locator(false).displayPath("a.b.Outer")).contains("src/main/java/a/b/Outer.java");
        assertThat(locator(true).displayPath("a.b.Outer"))
                .contains(baseDir.resolve("src/main/java/a/b/Outer.java").toString().replace('\\', '/'));
    }

    @Test
    void relative_link_is_relative_to_the_given_directory() {
        Path reportDir = baseDir.resolve("src/test/resources/archunit");

        assertThat(SourceLocator.relativeLink(reportDir, baseDir.resolve("src/main/java/a/b/Outer.java")))
                .isEqualTo("../../../main/java/a/b/Outer.java");
    }
}
