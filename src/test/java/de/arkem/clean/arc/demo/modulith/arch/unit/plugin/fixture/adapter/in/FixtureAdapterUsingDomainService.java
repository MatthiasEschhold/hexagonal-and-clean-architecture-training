package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.fixture.adapter.in;

import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.fixture.domain.service.FixtureDomainService;

/** Fixture for CleanArchitectureModesTest: an adapter must not access a domain service directly. */
public class FixtureAdapterUsingDomainService {
    private final FixtureDomainService domainService = new FixtureDomainService();

    public FixtureDomainService domainService() {
        return domainService;
    }
}
