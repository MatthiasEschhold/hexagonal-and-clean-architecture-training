package de.arkem.clean.arc.demo.modulith.arch.unit.plugin;

import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.rules.CleanArchitectureRules;
import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.rules.CleanArchitectureRules.ModeRules;

/**
 * Check modes of {@link CleanArchitecture}. A mode decides how finely the rings of the clean architecture
 * are split into layers. The layers and rules of each mode are defined in {@link CleanArchitectureRules}.
 */
public enum CleanArchitectureCheck {

    /**
     * All rings split into separate layers: domain model, domain service, use case in, use case out,
     * use case interactor, adapter in and adapter out. Classes outside every layer are checked as well.
     */
    ARCHITECTURAL_EXPRESSIVE,

    /**
     * Domain ring split into domain model and domain service. The use case ring and the adapter ring
     * are each checked as one layer ({@code useCase(...)}, {@code adapter(...)}).
     */
    DOMAIN_RING_ARCHITECTURAL_EXPRESSIVE,

    /**
     * Domain ring and use case ring split into separate layers. The adapter ring is checked as one layer
     * ({@code adapter(...)}).
     */
    DOMAIN_AND_USECASE_RING_ARCHITECTURAL_EXPRESSIVE,

    /**
     * Only the three rings as layers: domain, use case and adapter ({@code domain(...)}, {@code useCase(...)},
     * {@code adapter(...)}).
     */
    RINGS_AS_LAYERS;

    /**
     * @return layers and access rules of this mode
     */
    public ModeRules rules() {
        return switch (this) {
            case ARCHITECTURAL_EXPRESSIVE -> CleanArchitectureRules.ALL_RINGS;
            case DOMAIN_RING_ARCHITECTURAL_EXPRESSIVE -> CleanArchitectureRules.DOMAIN_RING;
            case DOMAIN_AND_USECASE_RING_ARCHITECTURAL_EXPRESSIVE -> CleanArchitectureRules.DOMAIN_AND_USECASE_RING;
            case RINGS_AS_LAYERS -> CleanArchitectureRules.RINGS_AS_LAYERS;
        };
    }
}
