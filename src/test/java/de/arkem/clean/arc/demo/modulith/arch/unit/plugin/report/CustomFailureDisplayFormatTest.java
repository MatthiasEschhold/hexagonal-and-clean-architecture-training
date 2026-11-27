package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ReportTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

class CustomFailureDisplayFormatTest {

    @TempDir
    Path baseDir;

    private String format(SourceLocator locator, List<String> messages) {
        return CustomFailureDisplayFormat.format("Rule", "MEDIUM", messages.size() + " times",
                ArchitectureViolations.parse(messages), locator);
    }

    private SourceLocator noSources() {
        return new SourceLocator(baseDir, List.of("src/main/java"), false);
    }

    @Test
    void groups_by_scope_and_aggregates_members() {
        List<String> lines = format(noSources(), List.of(METHOD_BETWEEN, FIELD_WITHIN, CONSTRUCTOR_WITHIN, METHOD_WITHIN_LINE_31))
                .lines().toList();

        assertThat(lines).containsExactly(
                "Architecture Violation [Priority: MEDIUM] - Rule 'Rule' was violated (4 times, 2 class dependencies):",
                "Violation between domain modules",
                "VehicleModuleClient -> GetVehicleByLicensePlate : fetch()",
                "Violation within one domain module",
                "VehicleController -> VehicleDbRepository : Constructor, field dbRepository, update()");
    }

    @Test
    void prints_unparsed_messages_at_the_end_without_package_prefixes() {
        List<String> lines = format(noSources(), List.of(FIELD_WITHIN, UNKNOWN)).lines().toList();

        assertThat(lines.get(lines.size() - 1)).isEqualTo("Something <Foo> weird happens");
    }

    @Test
    void lists_source_files_with_the_first_line_of_the_accessing_class() throws IOException {
        Path client = baseDir.resolve("src/main/java/de/arkem/demo/app/garage/order/adapter/out/vehicle/VehicleModuleClient.java");
        Path port = baseDir.resolve("src/main/java/de/arkem/demo/app/vehicle/usecase/in/GetVehicleByLicensePlate.java");
        for (Path file : List.of(client, port)) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, "class X {}");
        }

        List<String> lines = format(new SourceLocator(baseDir, List.of("src/main/java"), false), List.of(METHOD_BETWEEN))
                .lines().toList();

        assertThat(lines).contains(
                "    src/main/java/de/arkem/demo/app/garage/order/adapter/out/vehicle/VehicleModuleClient.java:21",
                "    src/main/java/de/arkem/demo/app/vehicle/usecase/in/GetVehicleByLicensePlate.java");
    }

    @Test
    void omits_links_for_classes_without_a_source_file() {
        assertThat(format(noSources(), List.of(METHOD_BETWEEN))).doesNotContain("src/main/java");
    }
}
