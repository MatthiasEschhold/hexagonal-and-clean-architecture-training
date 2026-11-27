package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import com.tngtech.archunit.base.HasDescription;
import com.tngtech.archunit.lang.FailureDisplayFormat;
import com.tngtech.archunit.lang.FailureMessages;
import com.tngtech.archunit.lang.Priority;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.lang.System.lineSeparator;
import static java.util.stream.Collectors.joining;

/**
 * Formats ArchUnit failures compactly: one line per class dependency.
 * <pre>
 * ClassA -> ClassB : method(), Constructor, field name
 * </pre>
 * Messages that cannot be parsed are printed unchanged (without package prefixes).
 */
public class CustomFailureDisplayFormat implements FailureDisplayFormat {

    private static final Pattern PACKAGE_PREFIX = Pattern.compile("\\b(?:[a-z_][a-z0-9_]*\\.)+(?=[A-Z])");
    private static final String MEMBER = "(<init>|<clinit>|[\\w$]+)";
    private static final String PARAMS = "(?:\\([^)]*\\))?";
    private static final Pattern ORIGIN_MEMBER = Pattern.compile(
            "^(Constructor|Method|Field|Static initializer) <([\\w$]+)\\." + MEMBER + PARAMS + "> (.*) in \\(.*\\)$");
    private static final Pattern ORIGIN_CLASS = Pattern.compile(
            "^Class <([\\w$]+)> (.*) in \\(.*\\)$");
    private static final Pattern TARGET = Pattern.compile(
            "<([\\w$]+)(?:\\." + MEMBER + PARAMS + ")?>");

    @Override
    public String formatFailure(HasDescription rule, FailureMessages failureMessages, Priority priority) {
        List<String> messages = failureMessages.stream().toList();
        List<String> unparsed = new ArrayList<>();
        Map<String, Map<String, Set<String>>> dependencies = new TreeMap<>();

        for (String message : messages) {
            String simple = PACKAGE_PREFIX.matcher(message).replaceAll("");
            if (!collect(simple, dependencies)) {
                unparsed.add(simple);
            }
        }

        List<String> lines = new ArrayList<>();
        dependencies.forEach((origin, targets) -> targets.forEach((target, members) ->
                lines.add(origin + " -> " + target + " : " + String.join(", ", members))));
        lines.addAll(unparsed);

        long dependencyCount = dependencies.values().stream().mapToLong(Map::size).sum();
        return String.format("Architecture Violation [Priority: %s] - Rule '%s' was violated (%s, %d class dependencies):%n%s",
                priority.asString(), rule.getDescription(), failureMessages.getInformationAboutNumberOfViolations(),
                dependencyCount, lines.stream().collect(joining(lineSeparator())));
    }

    private static boolean collect(String message, Map<String, Map<String, Set<String>>> dependencies) {
        Matcher member = ORIGIN_MEMBER.matcher(message);
        if (member.matches()) {
            String kind = member.group(1);
            String origin = member.group(2);
            String name = member.group(3);
            return add(dependencies, origin, member.group(4), memberLabel(kind, name));
        }
        Matcher clazz = ORIGIN_CLASS.matcher(message);
        if (clazz.matches()) {
            return add(dependencies, clazz.group(1), clazz.group(2), "Class");
        }
        return false;
    }

    private static boolean add(Map<String, Map<String, Set<String>>> dependencies, String origin, String description, String label) {
        Matcher target = TARGET.matcher(description);
        if (!target.find()) {
            return false;
        }
        dependencies.computeIfAbsent(origin, key -> new TreeMap<>())
                .computeIfAbsent(target.group(1), key -> new LinkedHashSet<>())
                .add(label);
        return true;
    }

    private static String memberLabel(String kind, String name) {
        return switch (kind) {
            case "Constructor" -> "Constructor";
            case "Method" -> name + "()";
            case "Field" -> "field " + name;
            default -> kind;
        };
    }
}
