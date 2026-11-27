package de.arkem.clean.arc.demo.modulith.arch.unit;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import de.arkem.clean.arc.demo.app.AppModule;

import static com.tngtech.archunit.library.modules.syntax.ModuleDependencyScope.consideringOnlyDependenciesBetweenModules;
import static com.tngtech.archunit.library.modules.syntax.ModuleRuleDefinition.modules;

/**
 * Checks the dependencies between the domain modules (vehicle, garage order, parts catalog, shared).
 * A module is the package annotated with {@link AppModule}. It may only depend on the modules
 * named in its {@code allowedDependencies}.
 */
@AnalyzeClasses(packages = "de.arkem.clean.arc.demo.app",
        importOptions = {ImportOption.DoNotIncludeTests.class,
                ImportOption.DoNotIncludeJars.class})
public class AppModuleTest {

    @ArchTest
    static final ArchRule modules_only_depend_on_their_allowed_modules = modules()
            .definedByAnnotation(AppModule.class, AppModule::name)
            .should().respectTheirAllowedDependenciesDeclaredIn("allowedDependencies",
                    consideringOnlyDependenciesBetweenModules());
}
