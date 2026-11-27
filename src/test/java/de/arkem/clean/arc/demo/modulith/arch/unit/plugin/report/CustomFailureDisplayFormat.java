package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import com.tngtech.archunit.base.HasDescription;
import com.tngtech.archunit.lang.FailureDisplayFormat;
import com.tngtech.archunit.lang.FailureMessages;
import com.tngtech.archunit.lang.Priority;

import java.util.ArrayList;
import java.util.List;

import static java.lang.System.lineSeparator;

/**
 * Formats ArchUnit failures compactly: one line per class dependency, grouped into violations
 * between domain modules and violations within one domain module. Below each dependency the source
 * files of both classes are listed, so that the IDE terminal can open them. The link of the accessing
 * class carries the line number of the first violation, if ArchUnit reports one.
 * <pre>
 * Violation between domain modules
 * ClassA -> ClassB : Constructor, field name, method()
 *     src/main/java/.../ClassA.java:21
 *     src/main/java/.../ClassB.java
 * Violation within one domain module
 * ClassC -> ClassD : method()
 *     ...
 * </pre>
 * Messages that cannot be parsed are printed unchanged (without package prefixes) at the end.
 * <p>
 * Configured in {@code archunit.properties} with {@code failureDisplayFormat}. Source files are looked up
 * by {@link SourceLocator}; start the build with {@code -Darchunit.failure.links=absolute} to print absolute paths.
 */
public class CustomFailureDisplayFormat implements FailureDisplayFormat {

    static final String BETWEEN_MODULES = "Violation between domain modules";
    static final String WITHIN_MODULE = "Violation within one domain module";

    private final SourceLocator locator = SourceLocator.fromSystemProperties();

    @Override
    public String formatFailure(HasDescription rule, FailureMessages failureMessages, Priority priority) {
        return format(rule.getDescription(), priority.asString(),
                failureMessages.getInformationAboutNumberOfViolations(), ArchitectureViolations.parse(failureMessages), locator);
    }

    static String format(String ruleDescription, String priority, String violationInfo,
                         ParsedViolations violations, SourceLocator locator) {
        List<String> lines = new ArrayList<>();
        appendSection(lines, BETWEEN_MODULES, violations.betweenModules(), locator);
        appendSection(lines, WITHIN_MODULE, violations.withinModule(), locator);
        lines.addAll(violations.unparsed());

        return String.format("Architecture Violation [Priority: %s] - Rule '%s' was violated (%s, %d class dependencies):%n%s",
                priority, ruleDescription, violationInfo, violations.dependencies().size(), String.join(lineSeparator(), lines));
    }

    private static void appendSection(List<String> lines, String heading, List<ClassDependency> dependencies, SourceLocator locator) {
        if (dependencies.isEmpty()) {
            return;
        }
        lines.add(heading);
        for (ClassDependency dependency : dependencies) {
            StringBuilder line = new StringBuilder(dependency.originSimpleName()).append(" -> ")
                    .append(dependency.targetSimpleName()).append(" : ")
                    .append(String.join(", ", dependency.memberLabels()));
            locator.displayPath(dependency.origin()).ifPresent(path -> line.append(lineSeparator()).append("    ").append(path)
                    .append(dependency.firstLine() > 0 ? ":" + dependency.firstLine() : ""));
            locator.displayPath(dependency.target()).ifPresent(path -> line.append(lineSeparator()).append("    ").append(path));
            lines.add(line.toString());
        }
    }
}
