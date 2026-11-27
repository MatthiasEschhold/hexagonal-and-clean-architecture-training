package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ClassDependency.Member;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses the violation messages of ArchUnit into class dependencies.
 * <p>
 * Supported message shapes: {@code Constructor|Method|Field|Static initializer <Class.member(...)> ... in (File.java:12)}
 * and {@code Class <Class> ... in (File.java:12)}. Everything else is returned as unparsed message.
 */
public final class ArchitectureViolations {

    private static final Pattern PACKAGE_PREFIX = Pattern.compile("\\b(?:[a-z_][a-z0-9_]*\\.)+(?=[A-Z])");

    private static final String CLASS = "((?:[a-z_][a-z0-9_]*\\.)*[A-Z][\\w$]*)";
    private static final String MEMBER = "(<init>|<clinit>|[\\w$]+)";
    private static final String PARAMS = "(?:\\([^)]*\\))?";
    private static final String LOCATION = " in \\([^:)]*:(\\d+)\\)$";
    private static final Pattern ORIGIN_MEMBER = Pattern.compile(
            "^(Constructor|Method|Field|Static initializer) <" + CLASS + "\\." + MEMBER + PARAMS + "> (.*)" + LOCATION);
    private static final Pattern ORIGIN_CLASS = Pattern.compile("^Class <" + CLASS + "> (.*)" + LOCATION);
    private static final Pattern TARGET = Pattern.compile("<" + CLASS + "(?:\\." + MEMBER + PARAMS + ")?>");

    private static final Comparator<DependencyKey> KEY_ORDER = Comparator
            .comparing((DependencyKey key) -> ClassDependency.simpleName(key.origin()))
            .thenComparing(key -> ClassDependency.simpleName(key.target()))
            .thenComparing(DependencyKey::origin)
            .thenComparing(DependencyKey::target);

    private ArchitectureViolations() {
    }

    private record DependencyKey(String origin, String target) {
    }

    private static final class Usage {
        private final TreeSet<Member> members = new TreeSet<>();
        private int firstLine;

        void add(Member member, int line) {
            members.add(member);
            if (line > 0 && (firstLine == 0 || line < firstLine)) {
                firstLine = line;
            }
        }
    }

    public static ParsedViolations parse(Collection<String> messages) {
        Map<DependencyKey, Usage> usages = new TreeMap<>(KEY_ORDER);
        List<String> unparsed = new ArrayList<>();

        for (String message : messages) {
            if (!collect(message, usages)) {
                unparsed.add(withoutPackages(message));
            }
        }

        List<ClassDependency> dependencies = new ArrayList<>();
        usages.forEach((key, usage) ->
                dependencies.add(new ClassDependency(key.origin(), key.target(), List.copyOf(usage.members), usage.firstLine)));
        return new ParsedViolations(dependencies, unparsed, messages.size());
    }

    /** Removes the package prefixes of all class names in a message. */
    public static String withoutPackages(String message) {
        return PACKAGE_PREFIX.matcher(message).replaceAll("");
    }

    private static boolean collect(String message, Map<DependencyKey, Usage> usages) {
        Matcher member = ORIGIN_MEMBER.matcher(message);
        if (member.matches()) {
            return add(usages, member.group(2), member.group(4), memberOf(member.group(1), member.group(3)),
                    Integer.parseInt(member.group(5)));
        }
        Matcher clazz = ORIGIN_CLASS.matcher(message);
        if (clazz.matches()) {
            return add(usages, clazz.group(1), clazz.group(2), new Member(3, "Class"), Integer.parseInt(clazz.group(3)));
        }
        return false;
    }

    private static boolean add(Map<DependencyKey, Usage> usages, String origin, String description, Member member, int line) {
        Matcher target = TARGET.matcher(description);
        if (!target.find()) {
            return false;
        }
        usages.computeIfAbsent(new DependencyKey(origin, target.group(1)), key -> new Usage()).add(member, line);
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
}
