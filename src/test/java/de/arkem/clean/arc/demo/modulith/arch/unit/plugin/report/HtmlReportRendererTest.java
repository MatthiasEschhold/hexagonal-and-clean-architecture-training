package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ReportTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

class HtmlReportRendererTest {

    @TempDir
    Path baseDir;

    private ReportLinks links() throws IOException {
        Path file = baseDir.resolve("src/main/java/de/arkem/demo/app/garage/order/adapter/out/vehicle/VehicleModuleClient.java");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "class X {}");
        return new ReportLinks(new SourceLocator(baseDir, List.of("src/main/java"), false), baseDir.resolve("src/test/resources/archunit"));
    }

    @Test
    void renders_passed_page() throws IOException {
        String html = HtmlReportRenderer.render(model(result("Rule A", List.of())), links());

        assertThat(html).startsWith("<!DOCTYPE html>").contains("PASSED", "No architecture violations were found.")
                .doesNotContain("class=\"dep\"");
    }

    @Test
    void renders_summary_sections_cards_and_links() throws IOException {
        String html = HtmlReportRenderer.render(model(result("Rule A", List.of(METHOD_BETWEEN, FIELD_WITHIN, CONSTRUCTOR_WITHIN))), links());

        assertThat(html).contains(
                "FAILED", "3 violations",
                "<h2>Rule A</h2>",
                "Violation between domain modules (1)",
                "Violation within one domain module (1)",
                "data-scope=\"between\"", "data-scope=\"within\"",
                "<span class=\"chip\">Constructor</span>", "<span class=\"chip\">field dbRepository</span>",
                "href=\"../../../main/java/de/arkem/demo/app/garage/order/adapter/out/vehicle/VehicleModuleClient.java\"",
                "VehicleModuleClient.java:21",
                "Module matrix");
        assertThat(html.split("class=\"dep\"", -1)).hasSize(3);
    }

    @Test
    void shows_module_names_without_the_common_package_prefix() throws IOException {
        String html = HtmlReportRenderer.render(model(result("Rule A", List.of(METHOD_BETWEEN))), links());

        assertThat(html).contains("<th scope=\"col\">garage.order</th>", "<th scope=\"col\">vehicle</th>");
    }

    @Test
    void escapes_all_dynamic_text() throws IOException {
        String html = HtmlReportRenderer.render(
                model(result("Rule <script>alert(1)</script> & \"x\"", List.of("<img src=x onerror=alert(2)> | 'y'"))), links());

        assertThat(html).doesNotContain("<script>alert(1)", "<img src=x");
        assertThat(html).contains("Rule &lt;script&gt;alert(1)&lt;/script&gt; &amp; &quot;x&quot;",
                "&lt;img src=x onerror=alert(2)&gt; | &#39;y&#39;");
    }

    @Test
    void is_self_contained() throws IOException {
        String html = HtmlReportRenderer.render(model(result("Rule A", List.of(METHOD_BETWEEN))), links());

        assertThat(html).doesNotContain("http://", "https://", "<link ", "src=\"");
        assertThat(html).contains("Content-Security-Policy", "prefers-color-scheme");
    }

    @Test
    void escape_handles_all_special_characters() {
        assertThat(HtmlReportRenderer.escape("&<>\"'")).isEqualTo("&amp;&lt;&gt;&quot;&#39;");
    }
}
