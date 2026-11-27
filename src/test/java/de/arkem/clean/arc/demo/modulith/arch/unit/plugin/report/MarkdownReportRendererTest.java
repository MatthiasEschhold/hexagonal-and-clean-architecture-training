package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ReportTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

class MarkdownReportRendererTest {

    @TempDir
    Path baseDir;

    private ReportLinks links() throws IOException {
        for (String file : List.of("garage/order/adapter/out/vehicle/VehicleModuleClient", "vehicle/usecase/in/GetVehicleByLicensePlate")) {
            Path path = baseDir.resolve("src/main/java/de/arkem/demo/app/" + file + ".java");
            Files.createDirectories(path.getParent());
            Files.writeString(path, "class X {}");
        }
        return new ReportLinks(new SourceLocator(baseDir, List.of("src/main/java"), false), baseDir.resolve("src/test/resources/archunit"));
    }

    @Test
    void renders_passed_status_without_rule_sections() throws IOException {
        String markdown = MarkdownReportRenderer.render(model(result("Rule A", List.of())), links());

        assertThat(markdown).contains("# Architecture report", "Generated: 2026-01-02T03:04:05Z", "**Status: PASSED**")
                .doesNotContain("## Rule A");
    }

    @Test
    void renders_failed_status_summary_and_tables_with_links() throws IOException {
        String markdown = MarkdownReportRenderer.render(model(result("Rule A", List.of(METHOD_BETWEEN, FIELD_WITHIN))), links());

        assertThat(markdown).contains(
                "**Status: FAILED** - 2 violations in 2 class dependencies",
                "## Rule A",
                "| 42 | 2 | 2 | 1 | 1 |",
                "### Violation between domain modules",
                "### Violation within one domain module",
                "| From | To | Accessing members |",
                "[VehicleModuleClient](../../../main/java/de/arkem/demo/app/garage/order/adapter/out/vehicle/VehicleModuleClient.java#L21)",
                "[GetVehicleByLicensePlate](../../../main/java/de/arkem/demo/app/vehicle/usecase/in/GetVehicleByLicensePlate.java)",
                "`fetch()`",
                "| VehicleController | VehicleDbRepository | `field dbRepository` |");
    }

    @Test
    void escapes_table_separators_in_unrecognized_messages() throws IOException {
        String markdown = MarkdownReportRenderer.render(model(result("Rule A", List.of("odd | message"))), links());

        assertThat(markdown).contains("### Unrecognized messages", "- odd \\| message");
    }
}
