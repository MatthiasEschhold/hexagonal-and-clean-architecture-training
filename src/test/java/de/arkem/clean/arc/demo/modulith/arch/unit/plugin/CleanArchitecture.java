package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.domain.properties.HasName;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;
import com.tngtech.archunit.library.Architectures.LayeredArchitecture;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ArchitectureReport;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.ArchitectureViolations;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report.RuleResult;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.rules.CleanArchitectureRules;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.rules.Layer;

import static com.tngtech.archunit.library.Architectures.layeredArchitecture;

/**
 * Fitness function for the clean architecture package template.
 * <p>
 * Create it with {@link #cleanArchitecture(CleanArchitectureCheck)} and configure the package identifiers of the
 * layers. The layers and access rules of each check mode are defined in {@link CleanArchitectureRules}.
 * Every call of {@link #check(JavaClasses)} also updates the architecture report, see {@link ArchitectureReport}.
 * <pre>{@code
 * CleanArchitecture.cleanArchitecture(CleanArchitectureCheck.ARCHITECTURAL_EXPRESSIVE)
 *         .domainModel("..domain.model..")
 *         .adapterIn("..adapter.in..")
 *         .applicationService("..parts.catalog.application..")
 *         .check(classes);
 * }</pre>
 * Instances are immutable: every configuration method returns a new instance, so always continue with the
 * returned value.
 */
public final class CleanArchitecture implements ArchRule {

    private final CleanArchitectureCheck check;
    private final Optional<String> overriddenDescription;
    private final Map<Layer, List<String>> packageIdentifiers;
    private final List<IgnoredDependency> ignoredDependencies;

    private CleanArchitecture(CleanArchitectureCheck check,
                              Optional<String> overriddenDescription,
                              Map<Layer, List<String>> packageIdentifiers,
                              List<IgnoredDependency> ignoredDependencies) {
        this.check = check;
        this.overriddenDescription = overriddenDescription;
        this.packageIdentifiers = packageIdentifiers;
        this.ignoredDependencies = ignoredDependencies;
    }

    public static CleanArchitecture cleanArchitecture(CleanArchitectureCheck check) {
        Map<Layer, List<String>> defaults = new EnumMap<>(Layer.class);
        for (Layer layer : Layer.values()) {
            defaults.put(layer, layer.defaultPackageIdentifiers());
        }
        return new CleanArchitecture(check, Optional.empty(), defaults, List.of());
    }

    // core layers (one package identifier each)

    public CleanArchitecture domainModel(String packageIdentifier) {
        return with(Layer.DOMAIN_MODEL, packageIdentifier);
    }

    public CleanArchitecture domainService(String packageIdentifier) {
        return with(Layer.DOMAIN_SERVICE, packageIdentifier);
    }

    public CleanArchitecture usecaseInteractor(String packageIdentifier) {
        return with(Layer.USECASE_INTERACTOR, packageIdentifier);
    }

    public CleanArchitecture adapterIn(String packageIdentifier) {
        return with(Layer.ADAPTER_IN, packageIdentifier);
    }

    public CleanArchitecture adapterOut(String packageIdentifier) {
        return with(Layer.ADAPTER_OUT, packageIdentifier);
    }

    public CleanArchitecture useCaseIn(String packageIdentifier) {
        return with(Layer.USECASE_IN, packageIdentifier);
    }

    public CleanArchitecture useCaseOut(String packageIdentifier) {
        return with(Layer.USECASE_OUT, packageIdentifier);
    }

    // ring layers, used by the ring based check modes

    public CleanArchitecture domain(String packageIdentifier) {
        return with(Layer.DOMAIN, packageIdentifier);
    }

    public CleanArchitecture useCase(String packageIdentifier) {
        return with(Layer.USECASE, packageIdentifier);
    }

    public CleanArchitecture adapter(String packageIdentifier) {
        return with(Layer.ADAPTER, packageIdentifier);
    }

    // pattern layers (several package identifiers, empty until configured)

    public CleanArchitecture supportingService(String... packageIdentifiers) {
        return with(Layer.SUPPORTING_SERVICE, packageIdentifiers);
    }

    public CleanArchitecture sharedOutputAdapter(String... packageIdentifiers) {
        return with(Layer.SHARED_OUTPUT_ADAPTER, packageIdentifiers);
    }

    public CleanArchitecture sharedKernel(String... packageIdentifiers) {
        return with(Layer.SHARED_KERNEL, packageIdentifiers);
    }

    public CleanArchitecture ignore(String... packageIdentifiers) {
        return with(Layer.IGNORED_PACKAGES, packageIdentifiers);
    }

    public CleanArchitecture adapterOutUseCaseIn(String... packageIdentifiers) {
        return with(Layer.ADAPTER_OUT_USE_CASE_IN, packageIdentifiers);
    }

    public CleanArchitecture applicationService(String... packageIdentifiers) {
        return with(Layer.APPLICATION_SERVICE, packageIdentifiers);
    }

    public CleanArchitecture events(String... packageIdentifiers) {
        return with(Layer.EVENTS, packageIdentifiers);
    }

    // ignored dependencies

    public CleanArchitecture ignoreDependency(Class<?> origin, Class<?> target) {
        return ignoreDependency(JavaClass.Predicates.equivalentTo(origin), JavaClass.Predicates.equivalentTo(target));
    }

    /**
     * @param origin fully qualified class name of the accessing class
     * @param target fully qualified class name of the accessed class
     */
    public CleanArchitecture ignoreDependency(String origin, String target) {
        return ignoreDependency(HasName.Predicates.name(origin), HasName.Predicates.name(target));
    }

    public CleanArchitecture ignoreDependency(DescribedPredicate<? super JavaClass> origin,
                                              DescribedPredicate<? super JavaClass> target) {
        List<IgnoredDependency> extended = new ArrayList<>(ignoredDependencies);
        extended.add(new IgnoredDependency(origin, target));
        return new CleanArchitecture(check, overriddenDescription, packageIdentifiers, List.copyOf(extended));
    }

    // ArchRule

    @Override
    public void check(JavaClasses classes) {
        LayeredArchitecture architecture = buildArchitecture();
        EvaluationResult result = architecture.evaluate(classes);
        ArchitectureReport.record(new RuleResult(check.name(), getDescription(), classes.size(),
                ArchitectureViolations.parse(result.getFailureReport().getDetails())));
        architecture.check(classes);
    }

    @Override
    public EvaluationResult evaluate(JavaClasses classes) {
        return buildArchitecture().evaluate(classes);
    }

    @Override
    public ArchRule because(String reason) {
        return Factory.withBecause(this, reason);
    }

    /**
     * Has no effect: all layers are always optional, so empty layers never fail the rule.
     */
    @Override
    public ArchRule allowEmptyShould(boolean allowEmptyShould) {
        return this;
    }

    @Override
    public CleanArchitecture as(String newDescription) {
        return new CleanArchitecture(check, Optional.of(newDescription), packageIdentifiers, ignoredDependencies);
    }

    @Override
    public String getDescription() {
        return overriddenDescription.orElseGet(() -> "Clean architecture fitness function in mode " + check);
    }

    // implementation

    private CleanArchitecture with(Layer layer, String... identifiers) {
        Map<Layer, List<String>> changed = new EnumMap<>(packageIdentifiers);
        changed.put(layer, List.of(identifiers));
        return new CleanArchitecture(check, overriddenDescription, Collections.unmodifiableMap(changed), ignoredDependencies);
    }

    private LayeredArchitecture buildArchitecture() {
        CleanArchitectureRules.ModeRules rules = check.rules();

        LayeredArchitecture architecture = rules.consideringAllDependencies()
                ? layeredArchitecture().consideringAllDependencies()
                : layeredArchitecture().consideringOnlyDependenciesInLayers();

        for (Layer layer : rules.layers()) {
            architecture = architecture.optionalLayer(layer.layerName())
                    .definedBy(packageIdentifiers.get(layer).toArray(new String[0]));
        }
        for (Map.Entry<Layer, List<Layer>> rule : rules.accessibleFrom().entrySet()) {
            String target = rule.getKey().layerName();
            String[] accessors = rule.getValue().stream().map(Layer::layerName).toArray(String[]::new);
            architecture = accessors.length == 0
                    ? architecture.whereLayer(target).mayNotBeAccessedByAnyLayer()
                    : architecture.whereLayer(target).mayOnlyBeAccessedByLayers(accessors);
        }

        architecture = architecture.withOptionalLayers(true).as(getDescription());
        for (IgnoredDependency ignoredDependency : ignoredDependencies) {
            architecture = architecture.ignoreDependency(ignoredDependency.origin(), ignoredDependency.target());
        }
        return architecture;
    }

    private record IgnoredDependency(DescribedPredicate<? super JavaClass> origin,
                                     DescribedPredicate<? super JavaClass> target) {
    }
}
