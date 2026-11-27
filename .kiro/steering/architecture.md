# Vertical Clean Architecture with tactical DDD for Java

This document describes how to structure a Java application as vertical modules with Clean Architecture
(ports and adapters) and tactical DDD. It is independent of a concrete project. `<root>` stands for the root
package of the application, e.g. `com.example.app`. The examples use the domain of the training repository
(vehicles, mileage, garage orders) with the sample root package `com.example.app`.

Assumptions: Java 17 or newer, constructor injection, a build with unit tests. Framework specifics
(Spring) are marked as such and apply only if the project uses that framework.

## Modularization

### Modules

- A **vertical module** is a package that is declared as module in its `package-info.java` with the project's
  `@AppModule` annotation (see "Verification").
- Modules are derived from the aggregate design: one module per aggregate, or per small group of aggregates that
  change together.
- A module is a direct subpackage of the root (`<root>/vehicle`) or lies one level deeper below a grouping package
  for a business area (`<root>/garage/order`). Choose one depth per business area. Modules are never nested in
  other modules.
- `shared` is a module that holds code used by several modules. It contains generic building blocks (for example
  base types for value objects) and no business logic of a single aggregate.
- Application-wide technical code (application class, `configuration`, security) lives outside the modules, in the
  root package or a separate package. It is intentionally not `shared`.
- Dependencies point from modules to `shared`, never from `shared` to a module.

### Module structure

Every module has the same layer structure:

```
<module>/
├── package-info.java         # @AppModule(name = "...", allowedDependencies = {...})
├── domain/
│   ├── model/                # aggregate root, entities, value objects
│   └── service/              # domain services (logic spanning several domain objects)
├── usecase/
│   ├── in/                   # use case input ports: use case interfaces, commands, queries
│   ├── interactor/           # use case implementations
│   └── out/                  # use case output ports: interfaces implemented by output adapters
├── application/              # optional: application service (see "Dependencies between modules")
└── adapter/
    ├── in/
    │   └── <adapter-type>/   # e.g. api (REST controller), event listener, scheduler, file reader
    │       └── resource/     # external representation, e.g. REST request/response classes
    └── out/
        └── <adapter-type>/   # e.g. db (repository, DB entities), masterdata (external service client),
                              # <other-module> (client of another module)
```

- Create only the subpackages a module needs.
- Name an adapter type package after the technology or the counterpart, e.g. `api`, `db`, `masterdata`.
- Test packages mirror the main packages.

### Aggregates

- An aggregate root is the only entry point for changing an aggregate. It protects the aggregate's invariants.
- Other aggregates are referenced by ID only, never by object reference.
- One repository (output adapter) per aggregate root. Child entities have no own repository.
- One transaction changes one aggregate.
- The aggregate root is located in `<module>/domain/model`, optionally in a subpackage named after the aggregate.
- New functionality belongs into the module of its aggregate. Create a new module only for a new aggregate.

## Layer rules

Dependencies between the packages of a module and between modules:

| Package | May be accessed by |
|---|---|
| `domain/model` | `domain/service`, `usecase/*`, `adapter/*`, `application` |
| `domain/service` | `usecase/interactor` |
| `usecase/in` | `adapter/in`, `usecase/interactor`, `application`; `adapter/out` of another module (module client) |
| `usecase/out` | `usecase/interactor`, `adapter/out` |
| `usecase/interactor` | nobody; interactors are wired by dependency injection |
| `adapter/in`, `adapter/out` | nobody; they are wired by dependency injection |

Consequences:

- `domain` depends on no other layer and contains no framework annotations (no Spring, JPA or Jackson).
- `usecase` depends on `domain` only, and its interactors depend on use case output ports and domain classes.
- Adapters depend on the use case ports (`usecase/in`, `usecase/out`) and on `domain`. They do not depend on `usecase/interactor`.
- Input adapters and output adapters do not depend on each other.
- Adapters of different modules do not depend on each other. Modules communicate through the patterns in
  "Dependencies between modules".
- Controllers return resource classes, never domain objects.
- Spring only: `@RestController` lives in `adapter/in/<type>`, `@Component` or `@Service` on interactors,
  `@Repository` or `@Component` on output adapters, `@Configuration` in a `configuration` package.
- Interactors and output adapters are package-private. Only use case ports, domain types, commands and resources that other
  packages need are public.

## Domain ring

The domain ring (`domain`) contains the business objects and rules. Business rules live in the aggregate, nowhere else.

### Rich domain model principle

- An aggregate root (e.g. `Vehicle`) encapsulates child entities (e.g. `ServiceRecord`) and value objects
  (e.g. `Vin`, `LicensePlate`).
- A child entity has an identity that is unique within its aggregate and exists only in the lifecycle of its
  aggregate root. An aggregate root has a unique identity and a lifecycle independent of other aggregate roots.
- Relationships between aggregate roots are ID references implemented as value objects. Their names end with `Ref`
  (e.g. a garage order refers to a vehicle with `VehicleRef`). The reference holds the ID as standard type, so it
  needs no type of the other module.
- Aggregate roots consist of child entities and value objects. Child entities consist of value objects.
- State changes happen through methods of the aggregate root that express a business operation, e.g.
  `vehicle.updateMileage(mileage)`. An aggregate has no setters.
- Do not expose mutable collections. Return `List.copyOf(...)` or an unmodifiable view.
- Offer a creation path that validates mandatory data (constructor or static factory like `createNewVehicle`) and
  a reconstitution path for output adapters that rebuild an aggregate from stored data.

### Fields of aggregates and entities

- Fields are value objects. Primitive types and standard types such as `int` or `String` are not allowed as fields
  of an aggregate or entity. `List` and `Set` of value objects or entities are the only exceptions.
- Fields are never `null`. Use `Optional` as return type of a getter for optional values, never as a field or
  parameter.
- Validate rules that span several value objects in the aggregate, in the constructor or factory method.

### Value objects

- Implement a value object as Java class with a constructor that validates its values. A value object is immutable.
- Fields use only primitive or standard types, or other value objects.
- A value object validates on creation and throws an `IllegalArgumentException` with a short message.
- Value objects are implemented based on a base class for value objects in `shared` (e.g. `StringValueObject`,
  `DoubleValueObject`), which uses the domain-primitives library (`io.github.domain-primitives`). The base class
  holds the basic constraints (e.g. not null, not blank), a subclass adds its own constraints.
- Equality, `hashCode` and `getValue()` come from the library's `ValueObject`. A value object has no setters.
- Commands and queries of use cases (see "Use case ring") are not value objects and may be records.

### Domain services

- A domain service holds business logic that does not belong to one aggregate, e.g. a risk score from several
  inputs. It is a plain class without framework annotations, has no state and depends on domain types only.
- Only interactors call domain services.

Example (aggregate root with value objects):

```java
public class Vehicle {
    private final Vin vin;
    private final LicensePlate licensePlate;
    private final List<MileageRecord> mileageRecords = new ArrayList<>();

    public Vehicle(Vin vin, LicensePlate licensePlate, Mileage mileage) {
        if (vin == null || licensePlate == null || mileage == null) {
            throw new IllegalArgumentException("vehicle is not valid");
        }
        this.vin = vin;
        this.licensePlate = licensePlate;
        this.mileageRecords.add(new MileageRecord(mileage, new RecordDate(LocalDateTime.now())));
    }

    public void updateMileage(Mileage mileage) {
        if (mileage == null || mileage.getValue() < latestMileage().getValue()) {
            throw new IllegalArgumentException("mileage must not decrease");
        }
        mileageRecords.add(new MileageRecord(mileage, new RecordDate(LocalDateTime.now())));
    }

    public Mileage latestMileage() {
        return mileageRecords.stream()
                .max(Comparator.comparing(record -> record.getRecordDate().getValue()))
                .orElseThrow()
                .getMileage();
    }

    public List<MileageRecord> mileageRecords() {
        return List.copyOf(mileageRecords);
    }
}

public class Mileage extends DoubleValueObject {        // value object, base class from shared
    private static final Consumer<Validation<Double>> CONSTRAINTS = Constraints.isGreatThanOrEqual(0.0);

    public Mileage(Double value) {
        super(value, CONSTRAINTS);
    }
}

public class Vin extends StringValueObject {            // value object, base class from shared
    private static final Consumer<Validation<String>> CONSTRAINTS = Constraints.isPattern("[A-HJ-NPR-Z0-9]{17}");

    public Vin(String value) {
        super(value, CONSTRAINTS);
    }
}

public class VehicleRef extends StringValueObject {     // reference to the aggregate root Vehicle of another module
    public VehicleRef(String vin) {
        super(vin);                                     // holds the ID as standard type, no type of the other module
    }
}

// MileageRecord (Mileage, RecordDate) and RecordDate follow the same pattern.
```

## Use case ring

The use case ring (`usecase`) orchestrates the flow of one business operation. It contains no business rules (they
belong in `domain`) and no technical details (they belong in `adapter`).

### Use Case Ports and interactors

- **Use case input port** (`usecase/in`): one interface per use case, normally with one method. The name is a verb
  phrase, e.g. `CreateVehicle`, `UpdateMileage`, `GetVehicleByVin`. Do not use a `UseCase` suffix and no CRUD
  interface per aggregate. Commands and queries with several parameters are records in `usecase/in`.
- **Interactor** (`usecase/interactor`): implements exactly one use case input port and is named
  `<UseCaseInputPort>Interactor`, e.g. `UpdateMileageInteractor`.
- **Use case output port** (`usecase/out`): one interface per capability the use case needs from the outside, named by
  action: `Save…`, `Find…` or `Load…` for the module's own persistence, `Fetch…` for other modules and external
  systems. Do not put a technology (`Db`, `Rest`) in the name.

### Rules

- An interactor uses constructor injection and depends only on use case output ports and domain classes (aggregates,
  value objects, domain services).
- Ports use domain types in their signatures: aggregate roots, entities, value objects and commands. DTOs, database
  entities and framework types (e.g. `ResponseEntity`) never appear in a use case port.
- An interactor orchestrates: For example it loads the aggregate through a use case output port, calls a method of the aggregate and
  saves the result through a use case output port and maybe published an event.  It does not repeat business rules or validations of the domain.
- A lookup that can find nothing returns `Optional<T>`. The interactor throws a `NoSuchElementException` with the
  ID in the message if the use case requires the object.
- Only adapters (and application services) call use case input ports. An interactor never calls an adapter directly, only
  through a use case output port.

Example:

```java
// usecase/in
public interface UpdateMileage {
    void update(Vin vin, Mileage mileage);
}

// usecase/out
public interface FindVehicle {
    Optional<Vehicle> findByVin(Vin vin);
}

public interface SaveVehicle {
    Vehicle save(Vehicle vehicle);
}

// usecase/interactor
@Component   // Spring only
class UpdateMileageInteractor implements UpdateMileage {
    private final FindVehicle findVehicle;
    private final SaveVehicle saveVehicle;

    UpdateMileageInteractor(FindVehicle findVehicle, SaveVehicle saveVehicle) {
        this.findVehicle = findVehicle;
        this.saveVehicle = saveVehicle;
    }

    @Override
    public void update(Vin vin, Mileage mileage) {
        Vehicle vehicle = findVehicle.findByVin(vin)
                .orElseThrow(() -> new NoSuchElementException("Vehicle with VIN " + vin.getValue() + " not found"));
        vehicle.updateMileage(mileage);   // the business rule is checked in the aggregate
        saveVehicle.save(vehicle);
    }
}
```

## Adapters ring

The adapters ring (`adapter`) connects the use case ring with the technical outside world, e.g. HTTP, messaging,
database and external services. It translates between external formats and domain types and contains no business
logic.

### Two-way mapping

- Parameters and return values of use case ports are domain types.
- Every adapter maps its external format (resource, database entity, response of an external API) to domain types
  and back, in a mapper class named `<DomainType>To<ExternalType>Mapper`, e.g. `VehicleToVehicleResourceMapper`.
  A mapping library such as MapStruct is allowed.
- External representations are named by their kind: `…Resource` (REST), `…DbEntity` (database), `…Dto` (external
  service). They are plain classes without business logic, kept in the adapter package that uses them.

### Input adapters (`adapter/in`)

- An input adapter is the entry for a technical trigger: e.g REST controller, event listener, scheduled job or file
  reader. It calls use case input ports.
- It depends on `usecase/in` and on domain types.

### Output adapters (`adapter/out`)

- An output adapter implements one or more use case output ports. E.g. it talks to a database, file system, message broker or
  external service.
- If it implements more than one use case output port, the ports must belong together, e.g. `FindVehicle` and `SaveVehicle` in
  one repository adapter for the aggregate `Vehicle`.
- It depends on `usecase/out` and on domain types.

Example:

```java
// adapter/in/api/resource
public class VehicleResource {
    private String vin;
    private String licensePlate;
    // getters and setters
}

// adapter/in/api
@RestController   // Spring only
@RequestMapping("/vehicle")
class VehicleController {
    private final VehicleToVehicleResourceMapper resourceMapper;
    private final GetVehicleByVin getVehicleByVin;

    VehicleController(VehicleToVehicleResourceMapper resourceMapper, GetVehicleByVin getVehicleByVin) {
        this.resourceMapper = resourceMapper;
        this.getVehicleByVin = getVehicleByVin;
    }

    @GetMapping("/{vin}")
    ResponseEntity<VehicleResource> readVehicle(@PathVariable String vin) {
        Vehicle vehicle = getVehicleByVin.get(new Vin(vin));
        return ResponseEntity.ok(resourceMapper.mapVehicleToResource(vehicle));
    }
}

// adapter/out/db
@Component   // Spring only
class VehicleDbRepository implements FindVehicle, SaveVehicle {
    private final VehicleCrudRepository crudRepository;
    private final VehicleToDbEntityMapper mapper;

    VehicleDbRepository(VehicleCrudRepository crudRepository, VehicleToDbEntityMapper mapper) {
        this.crudRepository = crudRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Vehicle> findByVin(Vin vin) {
        return crudRepository.findById(vin.getValue()).map(mapper::mapDbEntityToVehicle);
    }

    @Override
    public Vehicle save(Vehicle vehicle) {
        VehicleDbEntity saved = crudRepository.save(mapper.mapVehicleToDbEntity(vehicle));
        return mapper.mapDbEntityToVehicle(saved);
    }
}
```

## Dependencies between modules

- A module declares the modules it may use in `@AppModule(allowedDependencies = {...})`. Every dependency that is
  not declared is a violation. Declared dependencies must not form a cycle.
- A module uses another module only through its use case input ports (`usecase/in`) and the domain types that appear in
  their signatures. It never uses the other module's interactors, adapters or use case output ports.
- A module does not use the domain model of another module as its own model. It defines a local representation and
  translates at the boundary, so the other module can change its model without breaking this module.
- Use one of the following patterns. Do not call another module from a domain class or an interactor directly.

### Pattern 1: Module client (output adapter calls a use case input port)

Use it when a use case needs data of another module. The use case defines a use case output port with its own types.
An output adapter `adapter/out/<other-module>` implements the use case output port, calls the use case input port of the other module and
maps the result to the local model.

```java
// garage/order/usecase/out
public interface FetchVehicle {
    Optional<Vehicle> fetch(LicensePlate licensePlate);     // local types of this module
}

// garage/order/adapter/out/vehicle
class VehicleModuleClient implements FetchVehicle {
    private final com.example.app.vehicle.usecase.in.GetVehicleByLicensePlate getVehicleByLicensePlate;
    private final VehicleToOriginVehicleMapper mapper;
    // constructor omitted

    @Override
    public Optional<Vehicle> fetch(LicensePlate licensePlate) {
        var origin = getVehicleByLicensePlate.get(
                new com.example.app.vehicle.domain.model.vehicle.LicensePlate(licensePlate.getValue()));
        return Optional.ofNullable(origin).map(mapper::mapOriginVehicleToVehicle);
    }
}
```

### Pattern 2: Application service (orchestration across modules)

Use it when one request needs several modules, e.g. a view that combines data of two modules. The application
service lives in `<module>/application`, is called by an input adapter instead of a use case, calls use case input ports of
its own and of other modules and maps the models. It contains no business logic.

```java
// parts/catalog/application
public class PartsCatalogViewApplicationService {
    private final GetVehicleByVin getVehicleByVin;              // use case input port of another module
    private final LoadPartsCatalogView loadPartsCatalogView;    // use case input port of this module
    private final VehicleMapper mapper;                         // other model -> local model
    // constructor omitted

    public PartsCatalogView loadPartsCatalog(LoadPartsCatalogViewCommand command) {
        var vehicle = getVehicleByVin.get(new com.example.app.vehicle.domain.model.vehicle.Vin(command.vin()));
        return loadPartsCatalogView.load(new CategoryNumber(command.mainCategory()),
                new CategoryNumber(command.subCategory()), mapper.mapOriginVehicleToVehicle(vehicle));
    }
}
```

### Shared module

- `shared` holds only generic building blocks, e.g. base types for value objects. A concept is shared between
  modules only after an explicit decision. Otherwise each module keeps its own type.
- Add a type to `shared` only if every module that uses it needs exactly the same meaning.

## Verification

Architecture rules are verified by automated tests. The package names above are the contract of these tests.

- **Layer test** (ArchUnit): classes are assigned to layers by package pattern (`..domain.model..`,
  `..domain.service..`, `..usecase.in..`, `..usecase.interactor..`, `..usecase.out..`, `..adapter.in..`,
  `..adapter.out..`). The table in "Layer rules" is checked. The two patterns in "Dependencies between modules" are
  declared as exceptions, each with its package.
- **Module test** (ArchUnit modules API): modules are defined by the annotation, and each module may only depend on
  the modules named in `allowedDependencies`.
- Keep the generic rule engine separate from project code: reusable rule classes in a `plugin` package and the
  project specific tests next to it. Feature work changes only the project specific tests and the
  `@AppModule` declarations.

Module declaration (annotation in the root package, applied in every module root):

```java
// <root>/AppModule.java
@Documented
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PACKAGE)
public @interface AppModule {
    String name();
    String[] allowedDependencies() default {};
}

// <root>/garage/order/package-info.java
@AppModule(name = "Garage Order", allowedDependencies = {"Vehicle", "Shared"})
package com.example.app.garage.order;
```

Project specific tests:

```java
@AnalyzeClasses(packages = "com.example.app", importOptions = ImportOption.DoNotIncludeTests.class)
class CleanArchitectureTest {
    @ArchTest
    void clean_architecture_fitness_function(JavaClasses classes) {
        CleanArchitecture.cleanArchitecture(CleanArchitectureCheck.ARCHITECTURAL_EXPRESSIVE)
                .domainModel("..domain.model..")
                .domainService("..domain.service..")
                .adapterIn("..adapter.in..")
                .adapterOut("..adapter.out..")
                .usecaseInteractor("..usecase.interactor..")
                .useCaseIn("..usecase.in..")
                .useCaseOut("..usecase.out..")
                .applicationService("..application..")                   // pattern 2
                .adapterOutUseCaseIn("..adapter.out.vehicle..")          // pattern 1, one entry per module client
                .check(classes);
    }
}

@AnalyzeClasses(packages = "com.example.app", importOptions = ImportOption.DoNotIncludeTests.class)
class AppModuleTest {
    @ArchTest
    static final ArchRule modules_only_depend_on_their_allowed_modules = modules()
            .definedByAnnotation(AppModule.class, AppModule::name)
            .should().respectTheirAllowedDependenciesDeclaredIn("allowedDependencies",
                    consideringOnlyDependenciesBetweenModules());
}
```

## Checklist for new functionality

1. Find the aggregate. Put the code into its module, or create a module (with `@AppModule`) for a new aggregate.
2. Put business rules into the aggregate, entities, value objects or a domain service.
3. Add a use case input port (verb phrase), its interactor and the use case output ports it needs.
4. Add input adapters and output adapters with their mappers and external representations.
5. If another module is involved, use pattern 1 or 2, declare the dependency in `allowedDependencies` and register
   the package in the layer test.
6. Run the architecture tests together with the unit tests.
