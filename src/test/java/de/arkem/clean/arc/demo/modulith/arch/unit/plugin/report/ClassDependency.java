package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.rules.Layer;

import java.util.List;
import java.util.Set;

/**
 * All violations of one class accessing another class.
 *
 * @param origin    fully qualified name of the accessing class
 * @param target    fully qualified name of the accessed class
 * @param members   accessing members (constructors, fields, methods), sorted
 * @param firstLine first line reported in the accessing class, 0 if ArchUnit reports none
 */
public record ClassDependency(String origin, String target, List<Member> members, int firstLine) {

    private static final Set<String> LAYER_PACKAGES = Set.of(
            Layer.ADAPTER.layerName(), Layer.DOMAIN.layerName(), Layer.USECASE.layerName(), "application");

    public ClassDependency {
        members = List.copyOf(members);
    }

    /** Accessing member: constructors first, then fields, then methods and others, each sorted by name. */
    public record Member(int rank, String label) implements Comparable<Member> {
        @Override
        public int compareTo(Member other) {
            int result = Integer.compare(rank, other.rank);
            return result != 0 ? result : label.compareTo(other.label);
        }
    }

    public String originSimpleName() {
        return simpleName(origin);
    }

    public String targetSimpleName() {
        return simpleName(target);
    }

    public List<String> memberLabels() {
        return members.stream().map(Member::label).toList();
    }

    public String originModule() {
        return module(origin);
    }

    public String targetModule() {
        return module(target);
    }

    /** @return {@code true} if both classes belong to different domain modules */
    public boolean betweenModules() {
        return !originModule().equals(targetModule());
    }

    static String simpleName(String fullyQualifiedClassName) {
        return fullyQualifiedClassName.substring(fullyQualifiedClassName.lastIndexOf('.') + 1);
    }

    /** A domain module is the package in front of the first layer package. */
    static String module(String fullyQualifiedClassName) {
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
