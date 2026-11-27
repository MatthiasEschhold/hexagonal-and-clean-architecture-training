package de.arkem.clean.arc.demo.modulith.arch.unit;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.CleanArchitecture;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.CleanArchitectureCheck;

@AnalyzeClasses(packages = "de.arkem.clean.arc.demo.app",
        importOptions = {ImportOption.DoNotIncludeTests.class,
                ImportOption.DoNotIncludeJars.class})
public class CleanArchitectureTest {

    @ArchTest
    void clean_architecture_fitness_function(JavaClasses classes) {
        CleanArchitecture rule = CleanArchitecture.cleanArchitecture(CleanArchitectureCheck.ARCHITECTURAL_EXPRESSIVE)
                .domainModel("..domain.model..")
                .domainService("..domain.service..")
                .adapterIn("..adapter.in..")
                .adapterOut("..adapter.out..")
                .usecaseInteractor("..usecase.interactor..")
                .useCaseIn("..usecase.in..")
                .useCaseOut("..usecase.out..");
                //.applicationService("..parts.catalog.application..")
                //.adapterOutUseCaseIn("..garage.order.adapter.out.vehicle..");

        rule.check(classes);
    }
}
