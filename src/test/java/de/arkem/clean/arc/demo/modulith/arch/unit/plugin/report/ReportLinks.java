package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.nio.file.Path;
import java.util.Optional;

/**
 * Creates links from the report file to the source files of classes.
 *
 * @param locator   finds the source files
 * @param reportDir directory of the report file, links are relative to it
 */
record ReportLinks(SourceLocator locator, Path reportDir) {

    /** @return relative link to the source file of the class, empty if the file is not found */
    Optional<String> href(String fullyQualifiedClassName) {
        return locator.find(fullyQualifiedClassName).map(file -> SourceLocator.relativeLink(reportDir, file));
    }
}
