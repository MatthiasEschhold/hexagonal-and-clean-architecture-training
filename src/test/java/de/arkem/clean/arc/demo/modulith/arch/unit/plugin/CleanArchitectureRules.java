package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static de.arkem.clean.arc.demo.modulith.arch.unit.plugin.Layer.*;

/**
 * Layer definitions and access rules of every {@link CleanArchitectureCheck} mode.
 * <p>
 * {@code accessibleFrom(target, accessors...)} lists the only layers that may access {@code target}.
 * Every layer used in a rule must be listed in {@code layers(...)} of the same mode, otherwise the mode
 * cannot be created (checked when this class is loaded, see {@link ModeRules}).
 */
final class CleanArchitectureRules {

    private static final ModeRules ALL_RINGS = allRings();
    private static final ModeRules DOMAIN_AND_USECASE_RING = domainAndUseCaseRing();
    private static final ModeRules DOMAIN_RING = domainRing();
    private static final ModeRules RINGS_AS_LAYERS = ringsAsLayers();

    private CleanArchitectureRules() {
    }

    /**
     * @param consideringAllDependencies {@code true}: classes outside every layer are checked as well,
     *                                   {@code false}: only dependencies between classes of defined layers
     * @param layers                     layers defined in this mode
     * @param accessibleFrom             target layer to the only layers that may access it (empty: no layer)
     */
    record ModeRules(boolean consideringAllDependencies, List<Layer> layers, Map<Layer, List<Layer>> accessibleFrom) {
        ModeRules {
            for (Map.Entry<Layer, List<Layer>> rule : accessibleFrom.entrySet()) {
                List<Layer> used = new ArrayList<>(rule.getValue());
                used.add(rule.getKey());
                for (Layer layer : used) {
                    if (!layers.contains(layer)) {
                        throw new IllegalStateException("Layer " + layer + " is used in a rule but not defined in the mode");
                    }
                }
            }
        }
    }

    static ModeRules of(CleanArchitectureCheck check) {
        return switch (check) {
            case ARCHITECTURAL_EXPRESSIVE -> ALL_RINGS;
            case DOMAIN_AND_USECASE_RING_ARCHITECTURAL_EXPRESSIVE -> DOMAIN_AND_USECASE_RING;
            case DOMAIN_RING_ARCHITECTURAL_EXPRESSIVE -> DOMAIN_RING;
            case RINGS_AS_LAYERS -> RINGS_AS_LAYERS;
        };
    }

    private static final class Builder {
        private final boolean consideringAllDependencies;
        private List<Layer> layers = List.of();
        private final Map<Layer, List<Layer>> accessibleFrom = new EnumMap<>(Layer.class);

        Builder(boolean consideringAllDependencies) {
            this.consideringAllDependencies = consideringAllDependencies;
        }

        Builder layers(Layer... layers) {
            this.layers = List.of(layers);
            return this;
        }

        Builder accessibleFrom(Layer target, Layer... accessors) {
            accessibleFrom.put(target, List.of(accessors));
            return this;
        }

        Builder notAccessible(Layer target) {
            accessibleFrom.put(target, List.of());
            return this;
        }

        ModeRules build() {
            return new ModeRules(consideringAllDependencies, layers, Collections.unmodifiableMap(new EnumMap<>(accessibleFrom)));
        }
    }

    private static ModeRules allRings() {
        return new Builder(true)
                .layers(DOMAIN_MODEL,
                        DOMAIN_SERVICE,
                        USECASE_INTERACTOR,
                        ADAPTER_IN,
                        ADAPTER_OUT,
                        USECASE_IN,
                        USECASE_OUT,
                        SHARED_OUTPUT_ADAPTER,
                        SUPPORTING_SERVICE,
                        SHARED_KERNEL,
                        ADAPTER_OUT_USE_CASE_IN,
                        EVENTS,
                        APPLICATION_SERVICE,
                        IGNORED_PACKAGES)
                .accessibleFrom(DOMAIN_MODEL,
                        DOMAIN_SERVICE,
                        USECASE_OUT,
                        USECASE_IN,
                        ADAPTER_IN,
                        ADAPTER_OUT,
                        USECASE_INTERACTOR,
                        APPLICATION_SERVICE,
                        IGNORED_PACKAGES)
                .accessibleFrom(DOMAIN_SERVICE,
                        USECASE_INTERACTOR,
                        IGNORED_PACKAGES)
                .accessibleFrom(USECASE_INTERACTOR,
                        USECASE_IN,
                        USECASE_OUT,
                        ADAPTER_IN, //erlaubt auch direkte Nutzung des Interactor ohne Use Case => Full Mapping
                        ADAPTER_OUT, //erlaubt Nutzung eines Interactors, was nicht sinnvoll ist => Full Mapping
                        IGNORED_PACKAGES)
                .accessibleFrom(ADAPTER_IN,
                        IGNORED_PACKAGES)
                .accessibleFrom(ADAPTER_OUT,
                        IGNORED_PACKAGES)
                .accessibleFrom(USECASE_IN,
                        ADAPTER_IN,
                        USECASE_INTERACTOR,
                        IGNORED_PACKAGES,
                        ADAPTER_OUT_USE_CASE_IN,
                        EVENTS,
                        APPLICATION_SERVICE)
                .accessibleFrom(USECASE_OUT,
                        ADAPTER_OUT,
                        USECASE_INTERACTOR,
                        SHARED_OUTPUT_ADAPTER,
                        IGNORED_PACKAGES)
                .accessibleFrom(SHARED_OUTPUT_ADAPTER,
                        IGNORED_PACKAGES)
                .accessibleFrom(SUPPORTING_SERVICE,
                        USECASE_INTERACTOR,
                        DOMAIN_SERVICE,
                        IGNORED_PACKAGES)
                .accessibleFrom(SHARED_KERNEL,
                        DOMAIN_SERVICE,
                        USECASE_OUT,
                        USECASE_IN,
                        ADAPTER_IN,
                        ADAPTER_OUT,
                        USECASE_INTERACTOR,
                        DOMAIN_MODEL)
                .build();
    }

    private static ModeRules domainAndUseCaseRing() {
        return new Builder(false)
                .layers(DOMAIN_MODEL,
                        DOMAIN_SERVICE,
                        USECASE_INTERACTOR,
                        USECASE_IN,
                        USECASE_OUT,
                        ADAPTER,
                        IGNORED_PACKAGES,
                        SHARED_KERNEL,
                        SHARED_OUTPUT_ADAPTER,
                        ADAPTER_OUT_USE_CASE_IN,
                        EVENTS,
                        SUPPORTING_SERVICE,
                        APPLICATION_SERVICE)
                .accessibleFrom(DOMAIN_MODEL,
                        DOMAIN_SERVICE,
                        USECASE_OUT,
                        USECASE_IN,
                        ADAPTER,
                        USECASE_INTERACTOR,
                        IGNORED_PACKAGES,
                        SHARED_OUTPUT_ADAPTER,
                        APPLICATION_SERVICE)
                .accessibleFrom(DOMAIN_SERVICE,
                        USECASE_INTERACTOR,
                        IGNORED_PACKAGES)
                .accessibleFrom(USECASE_INTERACTOR,
                        USECASE_IN,
                        USECASE_OUT,
                        ADAPTER,
                        IGNORED_PACKAGES)
                .accessibleFrom(USECASE_IN,
                        ADAPTER,
                        USECASE_INTERACTOR,
                        DOMAIN_SERVICE,
                        IGNORED_PACKAGES,
                        ADAPTER_OUT_USE_CASE_IN,
                        EVENTS,
                        APPLICATION_SERVICE)
                .accessibleFrom(USECASE_OUT,
                        ADAPTER,
                        DOMAIN_SERVICE,
                        USECASE_INTERACTOR,
                        SHARED_OUTPUT_ADAPTER,
                        IGNORED_PACKAGES)
                .accessibleFrom(SHARED_OUTPUT_ADAPTER,
                        IGNORED_PACKAGES)
                .accessibleFrom(SUPPORTING_SERVICE,
                        USECASE_INTERACTOR,
                        DOMAIN_SERVICE,
                        IGNORED_PACKAGES)
                .accessibleFrom(SHARED_KERNEL,
                        DOMAIN_SERVICE,
                        USECASE_OUT,
                        USECASE_IN,
                        ADAPTER,
                        USECASE_INTERACTOR,
                        DOMAIN_MODEL,
                        IGNORED_PACKAGES)
                .build();
    }

    private static ModeRules domainRing() {
        return new Builder(false)
                .layers(DOMAIN_MODEL,
                        DOMAIN_SERVICE,
                        ADAPTER,
                        USECASE_INTERACTOR,
                        USECASE,
                        IGNORED_PACKAGES,
                        SHARED_KERNEL,
                        SHARED_OUTPUT_ADAPTER,
                        ADAPTER_OUT_USE_CASE_IN,
                        EVENTS,
                        SUPPORTING_SERVICE,
                        APPLICATION_SERVICE)
                .accessibleFrom(DOMAIN_MODEL,
                        DOMAIN_SERVICE,
                        USECASE,
                        ADAPTER,
                        USECASE_INTERACTOR,
                        IGNORED_PACKAGES,
                        SHARED_OUTPUT_ADAPTER,
                        APPLICATION_SERVICE)
                .accessibleFrom(DOMAIN_SERVICE,
                        USECASE_INTERACTOR,
                        IGNORED_PACKAGES)
                .accessibleFrom(SHARED_OUTPUT_ADAPTER,
                        USECASE,
                        DOMAIN_MODEL,
                        IGNORED_PACKAGES)
                .accessibleFrom(USECASE_INTERACTOR,
                        USECASE,
                        ADAPTER,
                        IGNORED_PACKAGES)
                .accessibleFrom(USECASE,
                        ADAPTER,
                        USECASE_INTERACTOR,
                        DOMAIN_SERVICE,
                        IGNORED_PACKAGES,
                        ADAPTER_OUT_USE_CASE_IN,
                        SHARED_OUTPUT_ADAPTER,
                        EVENTS,
                        APPLICATION_SERVICE)
                .accessibleFrom(SUPPORTING_SERVICE,
                        USECASE_INTERACTOR,
                        DOMAIN_SERVICE,
                        IGNORED_PACKAGES)
                .accessibleFrom(SHARED_KERNEL,
                        DOMAIN_SERVICE,
                        USECASE,
                        ADAPTER,
                        USECASE_INTERACTOR,
                        DOMAIN_MODEL,
                        IGNORED_PACKAGES)
                .build();
    }

    private static ModeRules ringsAsLayers() {
        return new Builder(false)
                .layers(DOMAIN,
                        USECASE,
                        ADAPTER,
                        IGNORED_PACKAGES,
                        SHARED_OUTPUT_ADAPTER,
                        SHARED_KERNEL,
                        SUPPORTING_SERVICE,
                        APPLICATION_SERVICE)
                .accessibleFrom(DOMAIN,
                        USECASE,
                        ADAPTER,
                        IGNORED_PACKAGES,
                        SHARED_OUTPUT_ADAPTER,
                        APPLICATION_SERVICE)
                .accessibleFrom(USECASE,
                        ADAPTER,
                        DOMAIN,
                        IGNORED_PACKAGES,
                        APPLICATION_SERVICE,
                        SHARED_OUTPUT_ADAPTER)
                .notAccessible(ADAPTER)
                .accessibleFrom(SHARED_OUTPUT_ADAPTER,
                        USECASE,
                        DOMAIN,
                        IGNORED_PACKAGES)
                .accessibleFrom(SUPPORTING_SERVICE,
                        DOMAIN,
                        IGNORED_PACKAGES)
                .accessibleFrom(SHARED_KERNEL,
                        DOMAIN,
                        USECASE,
                        ADAPTER,
                        IGNORED_PACKAGES)
                .build();
    }
}
