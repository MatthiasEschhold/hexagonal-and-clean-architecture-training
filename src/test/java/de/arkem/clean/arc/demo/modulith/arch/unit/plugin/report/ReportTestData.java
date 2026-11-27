package de.arkem.clean.arc.demo.modulith.arch.unit.plugin.report;

import java.time.Instant;
import java.util.List;

/** Realistic ArchUnit messages and models shared by the report tests. */
final class ReportTestData {

    static final String APP = "de.arkem.demo.app.";

    static final String FIELD_WITHIN = "Field <" + APP + "vehicle.adapter.in.api.VehicleController.dbRepository> has type <"
            + APP + "vehicle.adapter.out.db.VehicleDbRepository> in (VehicleController.java:0)";
    static final String METHOD_WITHIN_LINE_40 = "Method <" + APP + "vehicle.adapter.in.api.VehicleController.create("
            + APP + "vehicle.domain.model.Vehicle)> calls method <" + APP + "vehicle.adapter.out.db.VehicleDbRepository.save("
            + APP + "vehicle.domain.model.Vehicle)> in (VehicleController.java:40)";
    static final String METHOD_WITHIN_LINE_31 = "Method <" + APP + "vehicle.adapter.in.api.VehicleController.update(x)> calls method <"
            + APP + "vehicle.adapter.out.db.VehicleDbRepository.save(x)> in (VehicleController.java:31)";
    static final String CONSTRUCTOR_WITHIN = "Constructor <" + APP + "vehicle.adapter.in.api.VehicleController.<init>("
            + APP + "vehicle.adapter.out.db.VehicleDbRepository)> has parameter of type <"
            + APP + "vehicle.adapter.out.db.VehicleDbRepository> in (VehicleController.java:0)";
    static final String METHOD_BETWEEN = "Method <" + APP + "garage.order.adapter.out.vehicle.VehicleModuleClient.fetch(x)> calls method <"
            + APP + "vehicle.usecase.in.GetVehicleByLicensePlate.get(x)> in (VehicleModuleClient.java:21)";
    static final String CLASS_EXTENDS = "Class <" + APP + "x.y.Foo$Inner> extends class <" + APP + "x.y.Bar> in (Foo.java:0)";
    static final String STATIC_INITIALIZER = "Static initializer <" + APP + "x.y.Foo.<clinit>()> calls method <"
            + APP + "x.y.Bar.init()> in (Foo.java:5)";
    static final String UNKNOWN = "Something <" + APP + "x.Foo> weird happens";

    static final List<String> ALL = List.of(FIELD_WITHIN, METHOD_WITHIN_LINE_40, METHOD_WITHIN_LINE_31, CONSTRUCTOR_WITHIN,
            METHOD_BETWEEN, CLASS_EXTENDS, STATIC_INITIALIZER, UNKNOWN);

    private ReportTestData() {
    }

    static RuleResult result(String description, List<String> messages) {
        return new RuleResult("ARCHITECTURAL_EXPRESSIVE", description, 42, ArchitectureViolations.parse(messages));
    }

    static ReportModel model(RuleResult... results) {
        return new ReportModel(Instant.parse("2026-01-02T03:04:05Z"), List.of(results));
    }
}
