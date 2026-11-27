package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import org.junit.jupiter.api.Test;

import java.util.List;

import static de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ReportTestData.*;
import static org.assertj.core.api.Assertions.assertThat;

class ArchitectureViolationsTest {

    @Test
    void groups_all_messages_of_two_classes_into_one_dependency() {
        ParsedViolations parsed = ArchitectureViolations.parse(
                List.of(FIELD_WITHIN, METHOD_WITHIN_LINE_40, METHOD_WITHIN_LINE_31, CONSTRUCTOR_WITHIN));

        assertThat(parsed.violationCount()).isEqualTo(4);
        assertThat(parsed.dependencies()).hasSize(1);
        ClassDependency dependency = parsed.dependencies().get(0);
        assertThat(dependency.origin()).isEqualTo(APP + "vehicle.adapter.in.api.VehicleController");
        assertThat(dependency.target()).isEqualTo(APP + "vehicle.adapter.out.db.VehicleDbRepository");
    }

    @Test
    void sorts_members_constructor_then_fields_then_methods() {
        ParsedViolations parsed = ArchitectureViolations.parse(
                List.of(METHOD_WITHIN_LINE_40, METHOD_WITHIN_LINE_31, FIELD_WITHIN, CONSTRUCTOR_WITHIN));

        assertThat(parsed.dependencies().get(0).memberLabels())
                .containsExactly("Constructor", "field dbRepository", "create()", "update()");
    }

    @Test
    void uses_the_smallest_reported_line_and_ignores_line_zero() {
        ParsedViolations parsed = ArchitectureViolations.parse(
                List.of(FIELD_WITHIN, METHOD_WITHIN_LINE_40, METHOD_WITHIN_LINE_31));

        assertThat(parsed.dependencies().get(0).firstLine()).isEqualTo(31);
        assertThat(ArchitectureViolations.parse(List.of(FIELD_WITHIN)).dependencies().get(0).firstLine()).isZero();
    }

    @Test
    void classifies_between_modules_and_within_one_module() {
        ParsedViolations parsed = ArchitectureViolations.parse(List.of(METHOD_BETWEEN, FIELD_WITHIN));

        assertThat(parsed.betweenModules()).extracting(ClassDependency::originSimpleName).containsExactly("VehicleModuleClient");
        assertThat(parsed.withinModule()).extracting(ClassDependency::originSimpleName).containsExactly("VehicleController");
        ClassDependency between = parsed.betweenModules().get(0);
        assertThat(between.originModule()).isEqualTo("de.arkem.demo.app.garage.order");
        assertThat(between.targetModule()).isEqualTo("de.arkem.demo.app.vehicle");
    }

    @Test
    void parses_class_and_static_initializer_messages_and_inner_classes() {
        ParsedViolations parsed = ArchitectureViolations.parse(List.of(CLASS_EXTENDS, STATIC_INITIALIZER));

        assertThat(parsed.unparsed()).isEmpty();
        assertThat(parsed.dependencies()).hasSize(2);
        assertThat(parsed.dependencies().stream().map(ClassDependency::originSimpleName)).containsExactlyInAnyOrder("Foo$Inner", "Foo");
        assertThat(parsed.dependencies().stream().flatMap(dependency -> dependency.memberLabels().stream()))
                .containsExactlyInAnyOrder("Class", "Static initializer");
    }

    @Test
    void keeps_unknown_messages_without_package_prefixes() {
        ParsedViolations parsed = ArchitectureViolations.parse(List.of(UNKNOWN));

        assertThat(parsed.dependencies()).isEmpty();
        assertThat(parsed.unparsed()).containsExactly("Something <Foo> weird happens");
        assertThat(parsed.violationCount()).isEqualTo(1);
    }

    @Test
    void sorts_dependencies_by_class_names() {
        ParsedViolations parsed = ArchitectureViolations.parse(List.of(METHOD_BETWEEN, FIELD_WITHIN, CLASS_EXTENDS));

        assertThat(parsed.dependencies()).extracting(ClassDependency::originSimpleName)
                .containsExactly("Foo$Inner", "VehicleController", "VehicleModuleClient");
    }

    @Test
    void empty_input_is_empty_result() {
        assertThat(ArchitectureViolations.parse(List.of()).isEmpty()).isTrue();
        assertThat(ParsedViolations.none().isEmpty()).isTrue();
    }
}
