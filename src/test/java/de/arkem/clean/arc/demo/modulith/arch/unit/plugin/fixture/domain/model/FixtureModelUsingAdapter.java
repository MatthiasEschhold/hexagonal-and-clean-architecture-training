package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.fixture.domain.model;

import de.arkem.clean.arc.demo.modulith.arch.unit.plugin.fixture.adapter.in.FixtureAdapterUsingDomainService;

/** Fixture for CleanArchitectureModesTest: the domain model must not depend on an adapter. */
public class FixtureModelUsingAdapter {
    private final FixtureAdapterUsingDomainService adapter = new FixtureAdapterUsingDomainService();

    public FixtureAdapterUsingDomainService adapter() {
        return adapter;
    }
}
