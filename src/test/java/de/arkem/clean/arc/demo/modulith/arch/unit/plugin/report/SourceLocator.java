package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Finds the source file of a class below the project directory.
 * <p>
 * The project directory is the system property {@code basedir} (set by Surefire), otherwise the working directory.
 * Inner classes are mapped to the file of their outer class.
 */
public final class SourceLocator {

    /** Set to {@code absolute} to print absolute paths in the console output. */
    public static final String ABSOLUTE_LINKS_PROPERTY = "archunit.failure.links";

    private static final List<String> SOURCE_ROOTS = List.of("src/main/java", "src/test/java");

    private final Path baseDir;
    private final List<String> sourceRoots;
    private final boolean absolute;
    private final Map<String, Optional<Path>> cache = new HashMap<>();

    public SourceLocator(Path baseDir, List<String> sourceRoots, boolean absolute) {
        this.baseDir = baseDir.toAbsolutePath().normalize();
        this.sourceRoots = List.copyOf(sourceRoots);
        this.absolute = absolute;
    }

    public static SourceLocator fromSystemProperties() {
        return new SourceLocator(baseDirFromSystemProperties(), SOURCE_ROOTS,
                "absolute".equals(System.getProperty(ABSOLUTE_LINKS_PROPERTY)));
    }

    public static Path baseDirFromSystemProperties() {
        return Path.of(System.getProperty("basedir", System.getProperty("user.dir")));
    }

    public Path baseDir() {
        return baseDir;
    }

    /** @return absolute path of the source file, empty if it does not exist below the source roots */
    public synchronized Optional<Path> find(String fullyQualifiedClassName) {
        return cache.computeIfAbsent(fullyQualifiedClassName, this::search);
    }

    /** @return path for the console: relative to the project directory, or absolute if configured */
    public Optional<String> displayPath(String fullyQualifiedClassName) {
        return find(fullyQualifiedClassName)
                .map(file -> (absolute ? file : baseDir.relativize(file)).toString().replace('\\', '/'));
    }

    /** @return path of the file relative to the given directory, with forward slashes */
    public static String relativeLink(Path fromDirectory, Path file) {
        return fromDirectory.toAbsolutePath().normalize().relativize(file).toString().replace('\\', '/');
    }

    private Optional<Path> search(String fullyQualifiedClassName) {
        int lastDot = fullyQualifiedClassName.lastIndexOf('.');
        String packagePath = lastDot < 0 ? "" : fullyQualifiedClassName.substring(0, lastDot).replace('.', '/') + "/";
        String simpleName = fullyQualifiedClassName.substring(lastDot + 1);
        String outerClassName = simpleName.contains("$") ? simpleName.substring(0, simpleName.indexOf('$')) : simpleName;

        for (String sourceRoot : sourceRoots) {
            Path file = baseDir.resolve(sourceRoot + "/" + packagePath + outerClassName + ".java").normalize();
            if (Files.isRegularFile(file)) {
                return Optional.of(file);
            }
        }
        return Optional.empty();
    }
}
