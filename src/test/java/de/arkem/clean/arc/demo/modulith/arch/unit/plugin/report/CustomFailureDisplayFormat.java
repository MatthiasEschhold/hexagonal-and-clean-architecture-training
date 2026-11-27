package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import com.tngtech.archunit.base.HasDescription;
import com.tngtech.archunit.lang.FailureDisplayFormat;
import com.tngtech.archunit.lang.FailureMessages;
import com.tngtech.archunit.lang.Priority;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.rules.Layer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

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
 * A domain module is the package in front of the first layer package ({@code adapter}, {@code domain},
 * {@code usecase}, {@code application}). Messages that cannot be parsed are printed unchanged
 * (without package prefixes) at the end.
 * <p>
 * Source files are looked up below the project directory (system property {@code basedir}, set by Surefire,
 * otherwise the working directory). Paths are printed relative to it. Start the build with
 * {@code -Darchunit.failure.links=absolute} to print absolute paths, which also work when the terminal is not
 * located in the project directory.
 */
public class CustomFailureDisplayFormat implements FailureDisplayFormat {

    static final String BETWEEN_MODULES = "Violation between domain modules";
    static final String WITHIN_MODULE = "Violation within one domain module";
    static final String ABSOLUTE_LINKS_PROPERTY = "archunit.failure.links";

    private static final List<String> SOURCE_ROOTS = List.of("src/main/java", "src/test/java");
    private static final Set<String> LAYER_PACKAGES = Set.of(
            Layer.ADAPTER.layerName(), Layer.DOMAIN.layerName(), Layer.USECASE.layerName(), "application");
    private static final Pattern PACKAGE_PREFIX = Pattern.compile("\\b(?:[a-z_][a-z0-9_]*\\.)+(?=[A-Z])");

    private static final String CLASS = "((?:[a-z_][a-z0-9_]*\\.)*[A-Z][\\w$]*)";
    private static final String MEMBER = "(<init>|<clinit>|[\\w$]+)";
    private static final String PARAMS = "(?:\\([^)]*\\))?";
    private static final String LOCATION = " in \\([^:)]*:(\\d+)\\)$";
    private static final Pattern ORIGIN_MEMBER = Pattern.compile(
            "^(Constructor|Method|Field|Static initializer) <" + CLASS + "\\." + MEMBER + PARAMS + "> (.*)" + LOCATION);
    private static final Pattern ORIGIN_CLASS = Pattern.compile(
            "^Class <" + CLASS + "> (.*)" + LOCATION);
    private static final Pattern TARGET = Pattern.compile(
            "<" + CLASS + "(?:\\." + MEMBER + PARAMS + ")?>");

    private record ClassDependency(String origin, String target) implements Comparable<ClassDependency> {
        @Override
        public int compareTo(ClassDependency other) {
            int result = simpleName(origin).compareTo(simpleName(other.origin));
            if (result == 0) {
                result = simpleName(target).compareTo(simpleName(other.target));
            }
            if (result == 0) {
                result = origin.compareTo(other.origin);
            }
            return result != 0 ? result : target.compareTo(other.target);
        }

        boolean betweenModules() {
            return !module(origin).equals(module(target));
        }
    }

    /** Accessing member: constructors first, then fields, then methods and others, each sorted by name. */
    private record Member(int rank, String label) implements Comparable<Member> {
        @Override
        public int compareTo(Member other) {
            int result = Integer.compare(rank, other.rank);
            return result != 0 ? result : label.compareTo(other.label);
        }
    }

    /** All accessing members of one class dependency and the first reported line in the accessing class. */
    private static final class Usage {
        private final Set<Member> members = new TreeSet<>();
        private int firstLine;

        void add(Member member, int line) {
            members.add(member);
            if (line > 0 && (firstLine == 0 || line < firstLine)) {
                firstLine = line;
            }
        }
    }

    private final Map<String, Optional<String>> sourcePaths = new HashMap<>();

    @Override
    public String formatFailure(HasDescription rule, FailureMessages failureMessages, Priority priority) {
        List<String> unparsed = new ArrayList<>();
        Map<ClassDependency, Usage> dependencies = new TreeMap<>();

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

    private void appendSection(List<String> lines, String heading, Map<ClassDependency, Usage> dependencies,
                               boolean betweenModules) {
        List<String> section = new ArrayList<>();
        dependencies.forEach((dependency, usage) -> {
            if (dependency.betweenModules() == betweenModules) {
                section.add(format(dependency, usage));
            }
        });
        if (!section.isEmpty()) {
            lines.add(heading);
            lines.addAll(section);
        }
    }

    private String format(ClassDependency dependency, Usage usage) {
        StringBuilder line = new StringBuilder(simpleName(dependency.origin()))
                .append(" -> ").append(simpleName(dependency.target())).append(" : ");
        line.append(String.join(", ", usage.members.stream().map(Member::label).toList()));
        sourcePath(dependency.origin()).ifPresent(path -> line.append(lineSeparator()).append("    ").append(path)
                .append(usage.firstLine > 0 ? ":" + usage.firstLine : ""));
        sourcePath(dependency.target()).ifPresent(path -> line.append(lineSeparator()).append("    ").append(path));
        return line.toString();
    }

    private static boolean collect(String message, Map<ClassDependency, Usage> dependencies) {
        Matcher member = ORIGIN_MEMBER.matcher(message);
        if (member.matches()) {
            return add(dependencies, member.group(2), member.group(4), memberOf(member.group(1), member.group(3)),
                    Integer.parseInt(member.group(5)));
        }
        Matcher clazz = ORIGIN_CLASS.matcher(message);
        if (clazz.matches()) {
            return add(dependencies, clazz.group(1), clazz.group(2), new Member(3, "Class"),
                    Integer.parseInt(clazz.group(3)));
        }
        return false;
    }

    private static boolean add(Map<ClassDependency, Usage> dependencies, String origin, String description,
                               Member member, int line) {
        Matcher target = TARGET.matcher(description);
        if (!target.find()) {
            return false;
        }
        dependencies.computeIfAbsent(new ClassDependency(origin, target.group(1)), key -> new Usage())
                .add(member, line);
        return true;
    }

    private static Member memberOf(String kind, String name) {
        return switch (kind) {
            case "Constructor" -> new Member(0, "Constructor");
            case "Field" -> new Member(1, "field " + name);
            case "Method" -> new Member(2, name + "()");
            default -> new Member(3, kind);
        };
    }

    /**
     * Source file of a class below the project directory, e.g. {@code src/main/java/.../VehicleController.java}.
     * Empty if the file is not found. Inner classes are mapped to the file of their outer class.
     */
    private Optional<String> sourcePath(String fullyQualifiedClassName) {
        return sourcePaths.computeIfAbsent(fullyQualifiedClassName, this::findSourcePath);
    }

    private Optional<String> findSourcePath(String fullyQualifiedClassName) {
        Path baseDir = Path.of(System.getProperty("basedir", System.getProperty("user.dir"))).toAbsolutePath().normalize();
        String simpleName = simpleName(fullyQualifiedClassName);
        int lastDot = fullyQualifiedClassName.lastIndexOf('.');
        String packagePath = lastDot < 0 ? "" : fullyQualifiedClassName.substring(0, lastDot).replace('.', '/') + "/";
        String outerClassName = simpleName.contains("$") ? simpleName.substring(0, simpleName.indexOf('$')) : simpleName;
        boolean absolute = "absolute".equals(System.getProperty(ABSOLUTE_LINKS_PROPERTY));

        for (String sourceRoot : SOURCE_ROOTS) {
            Path file = baseDir.resolve(sourceRoot + "/" + packagePath + outerClassName + ".java");
            if (Files.isRegularFile(file)) {
                return Optional.of((absolute ? file : baseDir.relativize(file)).toString().replace('\\', '/'));
            }
        }
        return Optional.empty();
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
