package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.time.Instant;
import java.util.List;

/**
 * Data of one architecture report.
 *
 * @param generatedAt time of generation
 * @param results     evaluated rules
 */
public record ReportModel(Instant generatedAt, List<RuleResult> results) {

    public ReportModel {
        results = List.copyOf(results);
    }

    public int violationCount() {
        return results.stream().mapToInt(result -> result.violations().violationCount()).sum();
    }

    public int dependencyCount() {
        return results.stream().mapToInt(result -> result.violations().dependencies().size()).sum();
    }

    public boolean hasViolations() {
        return violationCount() > 0;
    }
}
