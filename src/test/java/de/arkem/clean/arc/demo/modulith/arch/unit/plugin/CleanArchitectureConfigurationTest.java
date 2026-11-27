package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression tests for the configuration handling of {@link CleanArchitecture}.
 */
class CleanArchitectureConfigurationTest {

    private static final String VEHICLE_MODULE_CLIENT =
            "de.arkem.clean.arc.demo.app.garage.order.adapter.out.vehicle.VehicleModuleClient";
    private static final String GET_VEHICLE_BY_LICENSE_PLATE =
            "de.arkem.clean.arc.demo.app.vehicle.usecase.in.GetVehicleByLicensePlate";

    private static final JavaClasses APPLICATION_CLASSES = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests())
            .importPackages("de.arkem.clean.arc.demo.app");

    /** Core layers only: the application service and the adapter-out use-case-in pattern are not configured. */
    private static CleanArchitecture unconfiguredPatterns() {
        return CleanArchitecture.cleanArchitecture(CleanArchitectureCheck.ARCHITECTURAL_EXPRESSIVE)
                .domainModel("..domain.model..")
                .domainService("..domain.service..")
                .adapterIn("..adapter.in..")
                .adapterOut("..adapter.out..")
                .usecaseInteractor("..usecase.interactor..")
                .useCaseIn("..usecase.in..")
                .useCaseOut("..usecase.out..");
    }

    private static CleanArchitecture configuredPatterns() {
        return unconfiguredPatterns()
                .applicationService("..parts.catalog.application..")
                .adapterOutUseCaseIn("..garage.order.adapter.out.vehicle..");
    }

    private static int violations(com.tngtech.archunit.lang.ArchRule rule) {
        return rule.evaluate(APPLICATION_CLASSES).getFailureReport().getDetails().size();
    }

    @Test
    void pattern_layers_remove_the_violations() {
        assertThat(violations(unconfiguredPatterns())).isPositive();
        assertThat(violations(configuredPatterns())).isZero();
    }

    @Test
    void as_and_because_keep_the_configuration() {
        assertThat(violations(configuredPatterns().as("custom description"))).isZero();
        assertThat(violations(configuredPatterns().because("a reason"))).isZero();
    }

    @Test
    void as_overrides_the_description() {
        assertThat(configuredPatterns().as("custom description").getDescription()).isEqualTo("custom description");
    }

    @Test
    void ignore_dependency_removes_exactly_that_dependency() {
        int plain = violations(unconfiguredPatterns());
        int ignored = violations(unconfiguredPatterns().ignoreDependency(VEHICLE_MODULE_CLIENT, GET_VEHICLE_BY_LICENSE_PLATE));

        assertThat(ignored).isPositive().isLessThan(plain);
    }

    @Test
    void configuration_does_not_change_the_original_instance() {
        CleanArchitecture original = unconfiguredPatterns();
        int before = violations(original);

        original.applicationService("..parts.catalog.application..")
                .adapterOutUseCaseIn("..garage.order.adapter.out.vehicle..");

        assertThat(violations(original)).isEqualTo(before);
    }
}
