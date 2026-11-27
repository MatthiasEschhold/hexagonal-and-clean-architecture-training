package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ReportTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

class ReportWriterTest {

    @TempDir
    Path baseDir;

    private ReportWriter writer(Path directory) {
        return new ReportWriter(directory, new SourceLocator(baseDir, List.of("src/main/java"), false));
    }

    @Test
    void writes_html_and_markdown_and_creates_the_directory() throws IOException {
        Path directory = baseDir.resolve("src/test/resources/archunit");

        writer(directory).write(model(result("Rule A", List.of(METHOD_BETWEEN))));

        assertThat(Files.readString(directory.resolve(ReportWriter.HTML_FILE))).contains("<h2>Rule A</h2>");
        assertThat(Files.readString(directory.resolve(ReportWriter.MARKDOWN_FILE))).contains("## Rule A");
    }

    @Test
    void a_new_result_of_the_same_rule_replaces_the_old_one() throws IOException {
        Path directory = baseDir.resolve("report");
        ArchitectureReport report = new ArchitectureReport(writer(directory));

        report.add(result("Rule A", List.of(METHOD_BETWEEN, FIELD_WITHIN)));
        report.add(result("Rule A", List.of()));

        assertThat(Files.readString(directory.resolve(ReportWriter.MARKDOWN_FILE))).contains("**Status: PASSED**");
    }

    @Test
    void different_rules_are_kept_side_by_side() throws IOException {
        Path directory = baseDir.resolve("report");
        ArchitectureReport report = new ArchitectureReport(writer(directory));

        report.add(result("Rule A", List.of(METHOD_BETWEEN)));
        report.add(result("Rule B", List.of(FIELD_WITHIN)));

        assertThat(Files.readString(directory.resolve(ReportWriter.MARKDOWN_FILE))).contains("## Rule A", "## Rule B");
    }

    @Test
    void does_not_fail_when_the_directory_cannot_be_written() throws IOException {
        Path blocker = baseDir.resolve("blocker");
        Files.writeString(blocker, "a file, not a directory");
        ArchitectureReport report = new ArchitectureReport(writer(blocker.resolve("report")));

        report.add(result("Rule A", List.of(METHOD_BETWEEN)));
    }
}
