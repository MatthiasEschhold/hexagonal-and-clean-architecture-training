package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks every {@link CleanArchitectureCheck} mode: each mode must be evaluable, accept the application
 * and detect deliberate violations in the fixture package.
 */
class CleanArchitectureModesTest {

    private static final JavaClasses APPLICATION_CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("de.arkem.clean.arc.demo.app");

    private static final JavaClasses FIXTURE_CLASSES = new ClassFileImporter()
            .importPackages("de.arkem.clean.arc.demo.modulith.arch.unit.plugin.fixture");

    private static CleanArchitecture rule(CleanArchitectureCheck check) {
        return CleanArchitecture.cleanArchitecture(check)
                .domainModel("..domain.model..")
                .domainService("..domain.service..")
                .adapterIn("..adapter.in..")
                .adapterOut("..adapter.out..")
                .usecaseInteractor("..usecase.interactor..")
                .useCaseIn("..usecase.in..")
                .useCaseOut("..usecase.out..")
                .domain("..domain..")
                .useCase("..usecase..")
                .adapter("..adapter..")
                .applicationService("..parts.catalog.application..")
                .adapterOutUseCaseIn("..garage.order.adapter.out.vehicle..");
    }

    @ParameterizedTest
    @EnumSource(CleanArchitectureCheck.class)
    void application_has_no_violations(CleanArchitectureCheck check) {
        assertThat(rule(check).evaluate(APPLICATION_CLASSES).hasViolation())
                .as("violations of the application in mode %s", check)
                .isFalse();
    }

    @ParameterizedTest
    @EnumSource(CleanArchitectureCheck.class)
    void deliberate_violation_is_detected(CleanArchitectureCheck check) {
        assertThat(FIXTURE_CLASSES.size()).as("imported fixture classes").isGreaterThan(0);
        assertThat(rule(check).evaluate(FIXTURE_CLASSES).hasViolation())
                .as("violation in the fixture package in mode %s", check)
                .isTrue();
    }
}
