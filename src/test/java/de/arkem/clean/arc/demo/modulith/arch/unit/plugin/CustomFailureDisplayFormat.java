package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import com.tngtech.archunit.base.HasDescription;
import com.tngtech.archunit.lang.FailureDisplayFormat;
import com.tngtech.archunit.lang.FailureMessages;
import com.tngtech.archunit.lang.Priority;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.lang.System.lineSeparator;

/**
 * Formats ArchUnit failures compactly: one line per class dependency, grouped into violations
 * between domain modules and violations within one domain module.
 * <pre>
 * Violation between domain modules
 * ClassA -> ClassB : method(), Constructor, field name
 * Violation within one domain module
 * ClassC -> ClassD : method()
 * </pre>
 * A domain module is the package in front of the first layer package ({@code adapter}, {@code domain},
 * {@code usecase}, {@code application}). Messages that cannot be parsed are printed unchanged
 * (without package prefixes) at the end.
 */
public class CustomFailureDisplayFormat implements FailureDisplayFormat {

    static final String BETWEEN_MODULES = "Violation between domain modules";
    static final String WITHIN_MODULE = "Violation within one domain module";

    private static final List<String> SOURCE_ROOTS = List.of("src/main/java", "src/test/java");
    private static final Set<String> LAYER_PACKAGES = Set.of("adapter", "domain", "usecase", "application");
    private static final Pattern PACKAGE_PREFIX = Pattern.compile("\\b(?:[a-z_][a-z0-9_]*\\.)+(?=[A-Z])");

    private static final String CLASS = "((?:[a-z_][a-z0-9_]*\\.)*[A-Z][\\w$]*)";
    private static final String MEMBER = "(<init>|<clinit>|[\\w$]+)";
    private static final String PARAMS = "(?:\\([^)]*\\))?";
    private static final Pattern ORIGIN_MEMBER = Pattern.compile(
            "^(Constructor|Method|Field|Static initializer) <" + CLASS + "\\." + MEMBER + PARAMS + "> (.*) in \\(.*\\)$");
    private static final Pattern ORIGIN_CLASS = Pattern.compile(
            "^Class <" + CLASS + "> (.*) in \\(.*\\)$");
    private static final Pattern TARGET = Pattern.compile(
            "<" + CLASS + "(?:\\." + MEMBER + PARAMS + ")?>");

    private record ClassDependency(String origin, String target) implements Comparable<ClassDependency> {
        private static final Comparator<ClassDependency> ORDER = Comparator
                .comparing((ClassDependency d) -> simpleName(d.origin))
                .thenComparing(d -> simpleName(d.target))
                .thenComparing(ClassDependency::origin)
                .thenComparing(ClassDependency::target);

        @Override
        public int compareTo(ClassDependency other) {
            return ORDER.compare(this, other);
        }

        boolean betweenModules() {
            return !module(origin).equals(module(target));
        }

        String format(Set<String> members) {
            String line = simpleName(origin) + " -> " + simpleName(target) + " : " + String.join(", ", members);
            return line + links(origin, target);
        }
    }

    @Override
    public String formatFailure(HasDescription rule, FailureMessages failureMessages, Priority priority) {
        List<String> unparsed = new ArrayList<>();
        Map<ClassDependency, Set<String>> dependencies = new TreeMap<>();

        for (String message : failureMessages) {
            if (!collect(message, dependencies)) {
                unparsed.add(PACKAGE_PREFIX.matcher(message).replaceAll(""));
            }
        }

        List<String> lines = new ArrayList<>();
        appendSection(lines, BETWEEN_MODULES, dependencies, true);
        appendSection(lines, WITHIN_MODULE, dependencies, false);
        lines.addAll(unparsed);

        return String.format("Architecture Violation [Priority: %s] - Rule '%s' was violated (%s, %d class dependencies):%n%s",
                priority.asString(), rule.getDescription(), failureMessages.getInformationAboutNumberOfViolations(),
                dependencies.size(), String.join(lineSeparator(), lines));
    }

    private static void appendSection(List<String> lines, String heading,
                                      Map<ClassDependency, Set<String>> dependencies, boolean betweenModules) {
        List<String> section = new ArrayList<>();
        dependencies.forEach((dependency, members) -> {
            if (dependency.betweenModules() == betweenModules) {
                section.add(dependency.format(members));
            }
        });
        if (!section.isEmpty()) {
            lines.add(heading);
            lines.addAll(section);
        }
    }

    private static boolean collect(String message, Map<ClassDependency, Set<String>> dependencies) {
        Matcher member = ORIGIN_MEMBER.matcher(message);
        if (member.matches()) {
            return add(dependencies, member.group(2), member.group(4), memberLabel(member.group(1), member.group(3)));
        }
        Matcher clazz = ORIGIN_CLASS.matcher(message);
        if (clazz.matches()) {
            return add(dependencies, clazz.group(1), clazz.group(2), "Class");
        }
        return false;
    }

    private static boolean add(Map<ClassDependency, Set<String>> dependencies, String origin, String description, String label) {
        Matcher target = TARGET.matcher(description);
        if (!target.find()) {
            return false;
        }
        dependencies.computeIfAbsent(new ClassDependency(origin, target.group(1)), key -> new LinkedHashSet<>())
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

    /**
     * Returns indented, project relative source paths of both classes, e.g.
     * {@code src/main/java/.../VehicleController.java}. IDE terminals turn such paths into links that open
     * the class. Classes whose source file is not found below the source roots are skipped.
     */
    private static String links(String... fullyQualifiedClassNames) {
        StringBuilder links = new StringBuilder();
        for (String fullyQualifiedClassName : fullyQualifiedClassNames) {
            sourcePath(fullyQualifiedClassName)
                    .ifPresent(path -> links.append(lineSeparator()).append("    ").append(path));
        }
        return links.toString();
    }

    private static Optional<String> sourcePath(String fullyQualifiedClassName) {
        String simpleName = simpleName(fullyQualifiedClassName);
        int lastDot = fullyQualifiedClassName.lastIndexOf('.');
        String packagePath = lastDot < 0 ? "" : fullyQualifiedClassName.substring(0, lastDot).replace('.', '/') + "/";
        String outerClassName = simpleName.contains("$") ? simpleName.substring(0, simpleName.indexOf('$')) : simpleName;
        return SOURCE_ROOTS.stream()
                .map(sourceRoot -> sourceRoot + "/" + packagePath + outerClassName + ".java")
                .filter(relativePath -> Files.isRegularFile(Path.of(relativePath)))
                .findFirst();
    }

    private static String simpleName(String fullyQualifiedClassName) {
        return fullyQualifiedClassName.substring(fullyQualifiedClassName.lastIndexOf('.') + 1);
    }

    private static String module(String fullyQualifiedClassName) {
        int lastDot = fullyQualifiedClassName.lastIndexOf('.');
        String packageName = lastDot < 0 ? "" : fullyQualifiedClassName.substring(0, lastDot);
        StringBuilder module = new StringBuilder();
        for (String segment : packageName.split("\\.")) {
            if (LAYER_PACKAGES.contains(segment)) {
                break;
            }
            module.append(module.length() == 0 ? "" : ".").append(segment);
        }
        return module.toString();
    }
}
