package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Writes the architecture report as HTML and Markdown file into a directory.
 */
public final class ReportWriter {

    public static final String HTML_FILE = "architecture-report.html";
    public static final String MARKDOWN_FILE = "architecture-report.md";

    private final Path directory;
    private final SourceLocator locator;

    public ReportWriter(Path directory, SourceLocator locator) {
        this.directory = directory.toAbsolutePath().normalize();
        this.locator = locator;
    }

    public void write(ReportModel model) throws IOException {
        ReportLinks links = new ReportLinks(locator, directory);
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(HTML_FILE), HtmlReportRenderer.render(model, links), StandardCharsets.UTF_8);
        Files.writeString(directory.resolve(MARKDOWN_FILE), MarkdownReportRenderer.render(model, links), StandardCharsets.UTF_8);
    }
}
