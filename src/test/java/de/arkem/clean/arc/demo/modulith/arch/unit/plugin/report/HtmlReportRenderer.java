package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Renders the architecture report as one self-contained HTML file: inline CSS and a little inline JavaScript,
 * no external resources. Without JavaScript the sections stay readable and collapsible ({@code <details>}).
 * All dynamic text is HTML-escaped.
 */
final class HtmlReportRenderer {

    private static final String STYLE = """
            :root{color-scheme:light dark;--bg:#fff;--fg:#1c1e21;--muted:#5f6368;--card:#f6f8fa;--border:#d0d7de;
            --ok:#1a7f37;--bad:#cf222e;--accent:#0969da;--chip:#e7ecf3}
            @media (prefers-color-scheme:dark){:root{--bg:#0d1117;--fg:#e6edf3;--muted:#9da7b3;--card:#161b22;
            --border:#30363d;--ok:#3fb950;--bad:#ff7b72;--accent:#58a6ff;--chip:#21262d}}
            *{box-sizing:border-box}
            body{margin:0;background:var(--bg);color:var(--fg);font:16px/1.5 system-ui,-apple-system,"Segoe UI",sans-serif}
            main{max-width:70rem;margin:0 auto;padding:1.5rem 1rem 4rem}
            h1{margin:0 0 .25rem;font-size:1.6rem}h2{margin:2rem 0 .5rem;font-size:1.25rem}
            a{color:var(--accent)}
            .meta{color:var(--muted);margin:0 0 1rem}
            .status{display:inline-block;padding:.25rem .75rem;border-radius:2rem;font-weight:600;border:2px solid}
            .status.ok{color:var(--ok);border-color:var(--ok)}.status.bad{color:var(--bad);border-color:var(--bad)}
            .stats{display:grid;grid-template-columns:repeat(auto-fit,minmax(10rem,1fr));gap:.75rem;margin:1rem 0}
            .stat{background:var(--card);border:1px solid var(--border);border-radius:.5rem;padding:.6rem .8rem}
            .stat b{display:block;font-size:1.5rem}.stat span{color:var(--muted);font-size:.85rem}
            .toolbar{display:flex;flex-wrap:wrap;gap:.5rem;align-items:center;margin:1rem 0;position:sticky;top:0;
            background:var(--bg);padding:.5rem 0;z-index:1}
            input,select,button{font:inherit;color:inherit;background:var(--card);border:1px solid var(--border);
            border-radius:.4rem;padding:.35rem .6rem}
            input{min-width:16rem;flex:1}
            details.scope{border:1px solid var(--border);border-radius:.5rem;margin:.75rem 0;background:var(--card)}
            details.scope>summary{cursor:pointer;padding:.6rem .9rem;font-weight:600}
            ul.deps{list-style:none;margin:0;padding:0 .9rem .6rem}
            li.dep{border-top:1px solid var(--border);padding:.6rem 0}
            .flow{font-weight:600}.arrow{color:var(--muted);padding:0 .25rem}
            .modules{color:var(--muted);font-size:.85rem}
            .chips{display:flex;flex-wrap:wrap;gap:.35rem;margin:.35rem 0}
            .chip{background:var(--chip);border-radius:.35rem;padding:.05rem .45rem;font:.85rem ui-monospace,monospace}
            .files{font:.85rem ui-monospace,monospace;color:var(--muted)}.files a{margin-right:1rem}
            table.matrix{border-collapse:collapse;margin:.5rem 0;font-size:.9rem}
            table.matrix th,table.matrix td{border:1px solid var(--border);padding:.3rem .6rem;text-align:center}
            table.matrix td.hot{background:color-mix(in srgb,var(--bad) 25%,transparent);font-weight:600}
            table.matrix th[scope=row]{text-align:left}
            .scroll{overflow-x:auto}
            .empty{padding:1rem;border:1px dashed var(--border);border-radius:.5rem}
            @media print{.toolbar{display:none}details.scope>summary{list-style:none}}
            """;

    private static final String SCRIPT = """
            (function(){
            var q=document.getElementById('q'),s=document.getElementById('scope'),c=document.getElementById('count');
            if(!q){return;}
            function apply(){
              var t=q.value.toLowerCase(),sc=s.value,shown=0;
              document.querySelectorAll('li.dep').forEach(function(li){
                var ok=(!t||li.dataset.search.indexOf(t)>-1)&&(!sc||li.dataset.scope===sc);
                li.hidden=!ok;if(ok){shown++;}
              });
              document.querySelectorAll('details.scope').forEach(function(d){
                d.hidden=!d.querySelector('li.dep:not([hidden])');
              });
              c.textContent=shown;
            }
            q.addEventListener('input',apply);s.addEventListener('change',apply);
            document.getElementById('expand').addEventListener('click',function(){
              document.querySelectorAll('details.scope').forEach(function(d){d.open=true;});});
            document.getElementById('collapse').addEventListener('click',function(){
              document.querySelectorAll('details.scope').forEach(function(d){d.open=false;});});
            })();
            """;

    private HtmlReportRenderer() {
    }

    static String render(ReportModel model, ReportLinks links) {
        StringBuilder html = new StringBuilder(8192);
        html.append("<!DOCTYPE html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n")
                .append("<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'\">\n")
                .append("<title>Architecture report</title>\n<style>").append(STYLE).append("</style>\n</head>\n<body>\n<main>\n");

        html.append("<h1>Architecture report</h1>\n<p class=\"meta\">Generated ")
                .append(escape(model.generatedAt().truncatedTo(ChronoUnit.SECONDS).toString())).append("</p>\n");

        if (model.hasViolations()) {
            html.append("<p><span class=\"status bad\" role=\"status\">&#10006; FAILED &ndash; ")
                    .append(model.violationCount()).append(" violations</span></p>\n");
        } else {
            html.append("<p><span class=\"status ok\" role=\"status\">&#10004; PASSED &ndash; no architecture violations</span></p>\n");
        }

        boolean first = true;
        for (RuleResult result : model.results()) {
            if (result.violations().isEmpty()) {
                continue;
            }
            renderRule(html, result, links, first);
            first = false;
        }
        if (first) {
            html.append("<p class=\"empty\">No architecture violations were found.</p>\n");
        }

        html.append("</main>\n<script>").append(SCRIPT).append("</script>\n</body>\n</html>\n");
        return html.toString();
    }

    private static void renderRule(StringBuilder html, RuleResult result, ReportLinks links, boolean withToolbar) {
        ParsedViolations violations = result.violations();
        html.append("<h2>").append(escape(result.description())).append("</h2>\n");
        html.append("<div class=\"stats\">")
                .append(stat(result.analyzedClasses(), "analyzed classes"))
                .append(stat(violations.violationCount(), "violations"))
                .append(stat(violations.dependencies().size(), "class dependencies"))
                .append(stat(violations.betweenModules().size(), "between domain modules"))
                .append(stat(violations.withinModule().size(), "within one domain module"))
                .append("</div>\n");

        if (withToolbar) {
            html.append("<div class=\"toolbar\" role=\"search\">")
                    .append("<input id=\"q\" type=\"search\" placeholder=\"Filter by class, module or member\" aria-label=\"Filter\">")
                    .append("<select id=\"scope\" aria-label=\"Scope\"><option value=\"\">All violations</option>")
                    .append("<option value=\"between\">Between domain modules</option>")
                    .append("<option value=\"within\">Within one domain module</option></select>")
                    .append("<button id=\"expand\" type=\"button\">Expand all</button>")
                    .append("<button id=\"collapse\" type=\"button\">Collapse all</button>")
                    .append("<span aria-live=\"polite\"><span id=\"count\">").append(violations.dependencies().size())
                    .append("</span> shown</span></div>\n");
        }

        ModuleNames names = ModuleNames.of(violations.dependencies());
        renderMatrix(html, violations.dependencies(), names);
        renderScope(html, "Violation between domain modules", "between", violations.betweenModules(), names, links);
        renderScope(html, "Violation within one domain module", "within", violations.withinModule(), names, links);

        if (!violations.unparsed().isEmpty()) {
            html.append("<details class=\"scope\" open><summary>Unrecognized messages (")
                    .append(violations.unparsed().size()).append(")</summary><ul class=\"deps\">");
            violations.unparsed().forEach(message -> html.append("<li class=\"files\">").append(escape(message)).append("</li>"));
            html.append("</ul></details>\n");
        }
    }

    private static String stat(int value, String label) {
        return "<div class=\"stat\"><b>" + value + "</b><span>" + escape(label) + "</span></div>";
    }

    private static void renderMatrix(StringBuilder html, List<ClassDependency> dependencies, ModuleNames names) {
        TreeSet<String> modules = new TreeSet<>();
        Map<String, Integer> counts = new TreeMap<>();
        for (ClassDependency dependency : dependencies) {
            modules.add(dependency.originModule());
            modules.add(dependency.targetModule());
            counts.merge(dependency.originModule() + "->" + dependency.targetModule(), 1, Integer::sum);
        }
        if (modules.size() < 2) {
            return;
        }
        html.append("<details class=\"scope\" open><summary>Module matrix (class dependencies, from row to column)</summary>")
                .append("<div class=\"scroll\" style=\"padding:0 .9rem .6rem\"><table class=\"matrix\"><thead><tr><th></th>");
        modules.forEach(module -> html.append("<th scope=\"col\">").append(escape(names.of(module))).append("</th>"));
        html.append("</tr></thead><tbody>");
        for (String from : modules) {
            html.append("<tr><th scope=\"row\">").append(escape(names.of(from))).append("</th>");
            for (String to : modules) {
                int count = counts.getOrDefault(from + "->" + to, 0);
                boolean between = !from.equals(to);
                html.append(count == 0 ? "<td>&middot;</td>" : "<td" + (between ? " class=\"hot\"" : "") + ">" + count + "</td>");
            }
            html.append("</tr>");
        }
        html.append("</tbody></table></div></details>\n");
    }

    private static void renderScope(StringBuilder html, String heading, String scope, List<ClassDependency> dependencies,
                                    ModuleNames names, ReportLinks links) {
        if (dependencies.isEmpty()) {
            return;
        }
        html.append("<details class=\"scope\" open><summary>").append(escape(heading)).append(" (")
                .append(dependencies.size()).append(")</summary><ul class=\"deps\">\n");
        for (ClassDependency dependency : dependencies) {
            html.append("<li class=\"dep\" data-scope=\"").append(scope).append("\" data-search=\"")
                    .append(escape(searchText(dependency))).append("\">")
                    .append("<div class=\"flow\">").append(escape(dependency.originSimpleName()))
                    .append("<span class=\"arrow\" aria-label=\"accesses\">&rarr;</span>")
                    .append(escape(dependency.targetSimpleName())).append("</div>")
                    .append("<div class=\"modules\">").append(escape(names.of(dependency.originModule())));
            if (dependency.betweenModules()) {
                html.append(" &rarr; ").append(escape(names.of(dependency.targetModule())));
            }
            html.append("</div><div class=\"chips\">");
            dependency.memberLabels().forEach(label -> html.append("<span class=\"chip\">").append(escape(label)).append("</span>"));
            html.append("</div><div class=\"files\">")
                    .append(fileLink(dependency.origin(), dependency.firstLine(), links))
                    .append(fileLink(dependency.target(), 0, links))
                    .append("</div></li>\n");
        }
        html.append("</ul></details>\n");
    }

    private static String fileLink(String fullyQualifiedName, int line, ReportLinks links) {
        String name = ClassDependency.simpleName(fullyQualifiedName) + ".java" + (line > 0 ? ":" + line : "");
        Optional<String> href = links.href(fullyQualifiedName);
        return href.map(path -> "<a href=\"" + escape(path.replace(" ", "%20")) + "\">" + escape(name) + "</a>")
                .orElse("<span>" + escape(name) + "</span>");
    }

    private static String searchText(ClassDependency dependency) {
        return (dependency.originSimpleName() + " " + dependency.targetSimpleName() + " " + dependency.originModule() + " "
                + dependency.targetModule() + " " + String.join(" ", dependency.memberLabels())).toLowerCase(Locale.ROOT);
    }

    /** Module names without the package prefix that all modules of the rule have in common. */
    private record ModuleNames(String prefix) {

        static ModuleNames of(List<ClassDependency> dependencies) {
            List<String[]> modules = dependencies.stream()
                    .flatMap(dependency -> java.util.stream.Stream.of(dependency.originModule(), dependency.targetModule()))
                    .distinct().map(module -> module.split("\\.")).toList();
            if (modules.isEmpty()) {
                return new ModuleNames("");
            }
            int common = modules.stream().mapToInt(segments -> segments.length).min().orElse(0) - 1;
            for (String[] segments : modules) {
                int same = 0;
                while (same < common && segments[same].equals(modules.get(0)[same])) {
                    same++;
                }
                common = same;
            }
            return new ModuleNames(String.join(".", java.util.Arrays.copyOf(modules.get(0), Math.max(common, 0))));
        }

        String of(String module) {
            return prefix.isEmpty() || !module.startsWith(prefix + ".") ? module : module.substring(prefix.length() + 1);
        }
    }

    static String escape(String text) {
        StringBuilder escaped = new StringBuilder(text.length() + 16);
        for (char character : text.toCharArray()) {
            switch (character) {
                case '&' -> escaped.append("&amp;");
                case '<' -> escaped.append("&lt;");
                case '>' -> escaped.append("&gt;");
                case '"' -> escaped.append("&quot;");
                case '\'' -> escaped.append("&#39;");
                default -> escaped.append(character);
            }
        }
        return escaped.toString();
    }
}
