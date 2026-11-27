package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.rules;

import java.util.List;

/**
 * Layers of the clean architecture template. The {@link #layerName()} is the name used inside ArchUnit.
 * Core layers default to the package identifier equal to their name, pattern layers are empty until configured.
 */
public enum Layer {
    DOMAIN_MODEL("domain.model", true),
    DOMAIN_SERVICE("domain.service", true),
    USECASE_INTERACTOR("usecase.interactor", true),
    ADAPTER_OUT("adapter.out", true),
    ADAPTER_IN("adapter.in", true),
    USECASE_IN("usecase.in", true),
    USECASE_OUT("usecase.out", true),
    DOMAIN("domain", true),
    USECASE("usecase", true),
    ADAPTER("adapter", true),
    SHARED_KERNEL("shared.kernel", false),
    SHARED_OUTPUT_ADAPTER("shared.output.adapter", false),
    SUPPORTING_SERVICE("supporting.service", false),
    EVENTS("events", false),
    ADAPTER_OUT_USE_CASE_IN("adapter.out.usecase.in", false),
    APPLICATION_SERVICE("application.service", false),
    IGNORED_PACKAGES("ignored.packages", false);

    private final String layerName;
    private final List<String> defaultPackageIdentifiers;

    Layer(String layerName, boolean defaultsToLayerName) {
        this.layerName = layerName;
        this.defaultPackageIdentifiers = defaultsToLayerName ? List.of(layerName) : List.of();
    }

    public String layerName() {
        return layerName;
    }

    public List<String> defaultPackageIdentifiers() {
        return defaultPackageIdentifiers;
    }
}
