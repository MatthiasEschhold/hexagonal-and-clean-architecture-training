package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regression tests for the configuration handling of {@link CleanArchitecture}.
 * They run on the fixture classes, so they do not depend on the application code of a lab.
 */
class CleanArchitectureConfigurationTest {

    private static final String FIXTURE_PACKAGE = "de.arkem.clean.arc.demo.modulith.arch.unit.plugin.fixture";
    private static final String ADAPTER = FIXTURE_PACKAGE + ".adapter.in.FixtureAdapterUsingDomainService";
    private static final String DOMAIN_SERVICE = FIXTURE_PACKAGE + ".domain.service.FixtureDomainService";

    private static final JavaClasses FIXTURE_CLASSES = new ClassFileImporter().importPackages(FIXTURE_PACKAGE);

    /** Core layers only: the fixture classes violate the rules. */
    private static CleanArchitecture withoutExceptions() {
        return CleanArchitecture.cleanArchitecture(CleanArchitectureCheck.ARCHITECTURAL_EXPRESSIVE)
                .domainModel("..domain.model..")
                .domainService("..domain.service..")
                .adapterIn("..adapter.in..")
                .adapterOut("..adapter.out..")
                .usecaseInteractor("..usecase.interactor..")
                .useCaseIn("..usecase.in..")
                .useCaseOut("..usecase.out..");
    }

    /** Pattern layer configuration that removes every violation of the fixtures. */
    private static CleanArchitecture withIgnoredFixtures() {
        return withoutExceptions().ignore("..fixture..");
    }

    private static int violations(ArchRule rule) {
        return rule.evaluate(FIXTURE_CLASSES).getFailureReport().getDetails().size();
    }

    @Test
    void pattern_layer_configuration_removes_the_violations() {
        assertThat(violations(withoutExceptions())).isPositive();
        assertThat(violations(withIgnoredFixtures())).isZero();
    }

    @Test
    void as_and_because_keep_the_configuration() {
        assertThat(violations(withIgnoredFixtures().as("custom description"))).isZero();
        assertThat(violations(withIgnoredFixtures().because("a reason"))).isZero();
    }

    @Test
    void as_overrides_the_description() {
        assertThat(withIgnoredFixtures().as("custom description").getDescription()).isEqualTo("custom description");
    }

    @Test
    void ignore_dependency_removes_exactly_that_dependency() {
        int plain = violations(withoutExceptions());
        int ignored = violations(withoutExceptions().ignoreDependency(ADAPTER, DOMAIN_SERVICE));

        assertThat(ignored).isPositive().isLessThan(plain);
    }

    @Test
    void configuration_does_not_change_the_original_instance() {
        CleanArchitecture original = withoutExceptions();
        int before = violations(original);

        original.ignore("..fixture..");

        assertThat(violations(original)).isEqualTo(before);
    }
}
