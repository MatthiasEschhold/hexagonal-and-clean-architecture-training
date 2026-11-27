package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static java.lang.System.lineSeparator;

/**
 * Renders the architecture report as Markdown. Class names are links to the source files, relative to the report.
 */
final class MarkdownReportRenderer {

    private MarkdownReportRenderer() {
    }

    static String render(ReportModel model, ReportLinks links) {
        StringBuilder md = new StringBuilder();
        line(md, "# Architecture report");
        line(md, "");
        line(md, "Generated: " + timestamp(model.generatedAt()));
        line(md, "");
        if (model.hasViolations()) {
            line(md, "**Status: FAILED** - " + model.violationCount() + " violations in " + model.dependencyCount()
                    + " class dependencies");
        } else {
            line(md, "**Status: PASSED** - no architecture violations");
        }
        for (RuleResult result : model.results()) {
            if (result.violations().isEmpty()) {
                continue;
            }
            line(md, "");
            line(md, "## " + result.description());
            line(md, "");
            line(md, "| Analyzed classes | Violations | Class dependencies | Between modules | Within one module |");
            line(md, "|---|---|---|---|---|");
            line(md, "| " + result.analyzedClasses() + " | " + result.violations().violationCount() + " | "
                    + result.violations().dependencies().size() + " | " + result.violations().betweenModules().size()
                    + " | " + result.violations().withinModule().size() + " |");
            section(md, "Violation between domain modules", result.violations().betweenModules(), links);
            section(md, "Violation within one domain module", result.violations().withinModule(), links);
            if (!result.violations().unparsed().isEmpty()) {
                line(md, "");
                line(md, "### Unrecognized messages");
                line(md, "");
                result.violations().unparsed().forEach(message -> line(md, "- " + cell(message)));
            }
        }
        return md.toString();
    }

    private static void section(StringBuilder md, String heading, List<ClassDependency> dependencies, ReportLinks links) {
        if (dependencies.isEmpty()) {
            return;
        }
        line(md, "");
        line(md, "### " + heading);
        line(md, "");
        line(md, "| From | To | Accessing members |");
        line(md, "|---|---|---|");
        for (ClassDependency dependency : dependencies) {
            String members = String.join(", ", dependency.memberLabels().stream().map(label -> "`" + label + "`").toList());
            line(md, "| " + classLink(dependency.origin(), dependency.firstLine(), links) + " | "
                    + classLink(dependency.target(), 0, links) + " | " + cell(members) + " |");
        }
    }

    private static String classLink(String fullyQualifiedName, int firstLine, ReportLinks links) {
        String simpleName = ClassDependency.simpleName(fullyQualifiedName);
        Optional<String> href = links.href(fullyQualifiedName);
        if (href.isEmpty()) {
            return cell(simpleName);
        }
        return "[" + cell(simpleName) + "](" + href.get().replace(" ", "%20") + (firstLine > 0 ? "#L" + firstLine : "") + ")";
    }

    private static String cell(String text) {
        return text.replace("|", "\\|");
    }

    private static String timestamp(Instant instant) {
        return instant.truncatedTo(ChronoUnit.SECONDS).toString();
    }

    private static void line(StringBuilder md, String text) {
        md.append(text).append(lineSeparator());
    }
}
