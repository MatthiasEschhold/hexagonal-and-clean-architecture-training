package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.util.List;

/**
 * Parsed ArchUnit violation messages.
 *
 * @param dependencies   one entry per class dependency, sorted by class names
 * @param unparsed       messages with an unknown format (without package prefixes)
 * @param violationCount number of ArchUnit messages
 */
public record ParsedViolations(List<ClassDependency> dependencies, List<String> unparsed, int violationCount) {

    public ParsedViolations {
        dependencies = List.copyOf(dependencies);
        unparsed = List.copyOf(unparsed);
    }

    public static ParsedViolations none() {
        return new ParsedViolations(List.of(), List.of(), 0);
    }

    public boolean isEmpty() {
        return violationCount == 0;
    }

    public List<ClassDependency> betweenModules() {
        return dependencies.stream().filter(ClassDependency::betweenModules).toList();
    }

    public List<ClassDependency> withinModule() {
        return dependencies.stream().filter(dependency -> !dependency.betweenModules()).toList();
    }
}
