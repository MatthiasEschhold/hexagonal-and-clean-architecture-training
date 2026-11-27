package de.arkem.clean.arc.demo.app;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks the root package of a domain module (annotate its {@code package-info.java}).
 * The architecture test {@code AppModuleTest} checks that a module only depends on the modules listed
 * in {@link #allowedDependencies()}.
 */
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PACKAGE)
public @interface AppModule {

    /** Unique name of the module, used by {@link #allowedDependencies()} of other modules. */
    String name();

    /** Names of the modules this module may depend on. */
    String[] allowedDependencies() default {};
}
