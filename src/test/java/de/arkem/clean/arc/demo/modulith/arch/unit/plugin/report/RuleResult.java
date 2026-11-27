package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

/**
 * Result of one evaluated architecture rule.
 *
 * @param mode            name of the check mode
 * @param description     description of the rule
 * @param analyzedClasses number of analyzed classes
 * @param violations      parsed violations, empty if the rule passed
 */
public record RuleResult(String mode, String description, int analyzedClasses, ParsedViolations violations) {

    /** Results with the same id replace each other in the report. */
    public String id() {
        return mode + "|" + description;
    }
}
