package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Collects the results of the evaluated architecture rules of a test run and writes the report
 * (HTML and Markdown) after each result.
 * <p>
 * Directory: system property {@code archunit.report.dir}, otherwise {@code src/test/resources/archunit}
 * below the project directory. A result replaces an earlier result of the same rule. Problems while writing
 * are printed to {@code System.err} and never fail the test.
 */
public final class ArchitectureReport {

    public static final String DIRECTORY_PROPERTY = "archunit.report.dir";
    static final String DEFAULT_DIRECTORY = "src/test/resources/archunit";

    private static final ArchitectureReport INSTANCE = new ArchitectureReport(null);

    private final ReportWriter fixedWriter;
    private final Map<String, RuleResult> results = new LinkedHashMap<>();

    /** @param writer writer to use, {@code null} to resolve directory and locator from the system properties on each write */
    ArchitectureReport(ReportWriter writer) {
        this.fixedWriter = writer;
    }

    /** Records the result in the report of this test run and rewrites the report files. */
    public static void record(RuleResult result) {
        INSTANCE.add(result);
    }

    synchronized void add(RuleResult result) {
        results.put(result.id(), result);
        try {
            fixedWriter().write(new ReportModel(Instant.now(), results.values().stream().toList()));
        } catch (IOException | RuntimeException e) {
            System.err.println("Architecture report could not be written: " + e);
        }
    }

    private ReportWriter fixedWriter() {
        if (fixedWriter != null) {
            return fixedWriter;
        }
        SourceLocator locator = SourceLocator.fromSystemProperties();
        return new ReportWriter(directory(locator), locator);
    }

    static Path directory(SourceLocator locator) {
        String configured = System.getProperty(DIRECTORY_PROPERTY);
        return configured == null ? locator.baseDir().resolve(DEFAULT_DIRECTORY) : locator.baseDir().resolve(configured);
    }
}
