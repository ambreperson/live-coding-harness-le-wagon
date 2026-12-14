# Architecture

This document explains how the CFP API is built and why. For usage and setup see [README.md](README.md); for agent-specific shortcuts see [CLAUDE.md](CLAUDE.md).

## Goals and starting point

The project was requested with Java and Spring Boot, a hexagonal (ports and adapters) architecture, SOLID principles and a strict test-driven loop (failing test first, then implementation). It started from a Spring Initializr skeleton (Java 25, Spring Boot 4.1.1, Maven).

Events can be created and listed (`POST /events`, `GET /events`), and proposals can be created for an existing event (`POST /proposals`). The rest of the proposal lifecycle and other domains (speakers, conferences...) will be added feature by feature on top of the current design. Everything below describes what exists today; planned items are listed under [Limitations and deliberate shortcuts](#limitations-and-deliberate-shortcuts).

## Layout and dependency rule

Code is organised as one package tree per domain under `conf.live.cfp.<domain>`. Two domains exist: `proposal` and `event`. Both follow the same layout, so the table below describes both with `proposal` as the example. `conf.live.cfp.config` holds beans shared by all domains (`TimeConfiguration`, which exposes a `Clock`) and the one class that links two domains (`EventCatalogConfiguration`).

| Package (under `conf.live.cfp.proposal`) | Role | May import |
|---|---|---|
| `domain` | `Proposal` aggregate, id value objects (`ProposalId`, `EventId`, `SpeakerId`), `ProposalStatus`, `InvalidProposalException`. Pure Java. | nothing from the project outside `domain`, no framework |
| `application` | Use case implementations (`CreateProposalService`). Plain classes, no Spring annotations. | `domain`, its own ports |
| `application.port.in` | What the outside can ask of the application: use case interfaces and commands (`CreateProposalUseCase`, `CreateProposalCommand`). | `domain` |
| `application.port.out` | What the application needs from the outside: the repository (`ProposalRepository`) and the event check (`EventCatalog`). | `domain` |
| `adapter.in.web` | REST controller, request and response DTOs, `@RestControllerAdvice`. | `application.port.in`, `domain`, Spring, Jakarta |
| `adapter.out.persistence` | JPA entity, Spring Data repository, `ProposalPersistenceAdapter` implementing `ProposalRepository`. | `application.port.out`, `domain`, Spring, Jakarta |
| `config` | Composition root: binds use cases to adapters. | everything in the domain |

The event domain has the same packages: `Event`, `EventId` and `InvalidEventException` in `domain`; `CreateEventService` and `ListEventsService` in `application`; `CreateEventUseCase`, `ListEventsUseCase`, `CreateEventCommand` in `application.port.in`; `EventRepository` in `application.port.out`; `EventController`, `CreateEventRequest`, `EventResponse`, `EventExceptionHandler` in `adapter.in.web`; `EventJpaEntity`, `EventJpaRepository`, `EventPersistenceAdapter` in `adapter.out.persistence`; `EventConfiguration` in `config`.

The dependency rule is: dependencies point inward. `domain` and `application` import no Spring, Jakarta or Jackson. `domain` does not import `application`, `adapter` or `config`. `application` does not import `adapter` or `config`. `adapter.in` and `adapter.out` do not import each other.

A domain does not import another domain's `application` or `adapter` code. When `proposal` needs something from `event`, it declares its own outbound port (`EventCatalog`) and the wiring in `conf.live.cfp.config` connects that port to the event repository.

Reason: the business rules and use cases can be tested and changed without a web or database framework, and either adapter can be replaced without touching them. Trade-off: every use case needs a port interface, a command and a hand-written mapping at each boundary, which is more code than a layered CRUD service for the same behaviour.

Adapters, DTOs, the JPA entities and the configuration classes are package-private. Only the ports, the domain types and the use case implementations (`CreateProposalService`, `CreateEventService`, `ListEventsService`, which `config` must instantiate from another package) are public. Their tests live in the same package for that reason.

## Request flow

`POST /proposals`, from HTTP to database:

1. `ProposalController` receives the JSON body as `CreateProposalRequest`; `@Valid` checks field presence.
2. `CreateProposalRequest.toCommand()` builds a `CreateProposalCommand` with `EventId` and `SpeakerId` value objects.
3. The controller calls `CreateProposalUseCase.create(...)`, implemented by `CreateProposalService`.
4. The service calls `EventCatalog.exists(eventId)`. In production this is the lambda bound in `EventCatalogConfiguration`, which calls `EventRepository.findById` on the event domain. An unknown event stops the flow here with `InvalidProposalException("event not found")`.
5. The service calls `Proposal.create(ProposalId.generate(), ..., clock.instant())`, which enforces the invariants and returns a `DRAFT` proposal.
6. The service calls `ProposalRepository.save(...)`, implemented by `ProposalPersistenceAdapter`, which maps the aggregate to `ProposalJpaEntity` and saves it through `ProposalJpaRepository`.
7. The controller maps the returned `Proposal` to `ProposalResponse` and answers `201 Created` with a `Location` header built from the current request URL plus `/{id}`.

`POST /events` follows the same shape without the cross-domain step: `EventController`, `CreateEventRequest.toCommand()`, `CreateEventUseCase` implemented by `CreateEventService`, `Event.create(EventId.generate(), ...)`, `EventRepository.save(...)` implemented by `EventPersistenceAdapter`, then `201 Created` with a `Location` header.

`GET /events` calls `ListEventsUseCase`, implemented by `ListEventsService`. The service sorts the events by date in Java after `findAll()`, not in the database query.

Failures: a missing field raises `MethodArgumentNotValidException` (step 1); a broken domain rule raises `InvalidProposalException` (steps 4 and 5). An unknown event therefore gives the same `400` as a broken rule, with `event not found` in `detail`. The proposal failures become `400` `ProblemDetail` responses in `ProposalExceptionHandler`, and the event failures in `EventExceptionHandler`. Each handler is declared with `basePackageClasses` pointing at its own controller, so it only applies to controllers in its own web package.

The use cases return the domain objects to the controllers, which map them to DTOs. Trade-off: the web adapter depends on domain types, which is allowed by the rule above, and no separate result type exists.

## Wiring of use cases

Each domain has a composition root in its own `config` package:

- `ProposalConfiguration` declares a `@Bean` for `CreateProposalUseCase`, built from the `ProposalRepository`, the `EventCatalog` and the `Clock`.
- `EventConfiguration` declares `@Bean`s for `CreateEventUseCase` and `ListEventsUseCase`, both built from the `EventRepository`.
- `EventCatalogConfiguration`, in the shared `conf.live.cfp.config` package, binds `EventCatalog` to the event repository. It is the only place where the proposal domain and the event domain meet. The binding is a lambda that converts the proposal `EventId` to the event domain's `EventId` and checks `findById`.

Adapters are package-private `@Component`s found by component scanning.

Reason: this keeps `application` free of Spring annotations, which the architecture tests check. Trade-off: each new use case needs an explicit `@Bean` declaration, and forgetting it fails at startup (no bean for the use case interface), not at compile time.

## Domain model and persistence model

`Proposal` and `Event` (domain) are separate from `ProposalJpaEntity` and `EventJpaEntity` (persistence), mapped by hand in `ProposalPersistenceAdapter` and `EventPersistenceAdapter`. Both aggregates are immutable and have a private constructor with two factories:

- `create(...)` enforces the invariants and, for `Proposal`, always yields `DRAFT`.
- `restore(...)` rebuilds an aggregate from storage without re-validating. It exists so that loading does not replay creation rules (see the Javadoc on the method).

The length limits are constants on the domain classes (`Proposal.TITLE_MAX_LENGTH`, `Proposal.DESCRIPTION_MAX_LENGTH`). The proposal JPA column definitions reuse them, so the schema and the rule cannot diverge. `EventJpaEntity` does not: its `name` column has no length, so the limit `Event.NAME_MAX_LENGTH` is enforced only in the domain.

Effect of the split: the domain carries no Jakarta annotations (checked by the architecture tests), and only the JPA entities have the no-argument constructor that JPA needs. Trade-off: two models and a mapper to keep in sync for every field added. The persistence adapter tests save an aggregate, reload it and compare the result (`ProposalPersistenceAdapterTest` with a recursive comparison, `EventPersistenceAdapterTest` field by field), which catches a field missing from the mapping.

The database schema is generated by Hibernate (see limitations). The proposal table stores the event reference in the column `event_id`, a plain UUID with no foreign key.

## Validation

Validation is split on purpose:

- The web DTOs only check presence. `CreateProposalRequest` has `@NotNull` on the ids and `@NotBlank` on title and description; `CreateEventRequest` has `@NotBlank` on the name and `@NotNull` on the two dates. All missing fields are reported together under `errors` in the `ProblemDetail`, so a client fixes everything in one round trip.
- Business rules live in the domain. A violation raises `InvalidProposalException` or `InvalidEventException`, mapped to `400` with the message in `detail`. Only the first violated rule is reported, because the domain throws at the first failure. For events, the checks run in this order: id, date, CFP deadline, deadline not after the date, name.
- The existence of the event referenced by a proposal is a business rule too. It is checked by the use case through the `EventCatalog` port, not by the DTO.

Reason: the DTO check exists to report every missing field at once, while the rules themselves stay in the domain next to the aggregate they protect. Trade-off: a request that is both incomplete and too long is rejected in two steps.

The id value objects also reject `null` themselves (`EventId` of the event domain with `InvalidEventException`, `ProposalId`, `EventId` and `SpeakerId` of the proposal domain with `InvalidProposalException`).

## Time and ids

- Time: `Clock` is a bean (`Clock.systemUTC()` in `TimeConfiguration`) injected into `CreateProposalService`, which reads `clock.instant()` and passes the `Instant` to the domain, so the domain never reads the system time. Tests use `Clock.fixed(...)`. `Event` stores no creation time, so the event use cases do not use the clock.
- Ids: `ProposalId.generate()` and `EventId.generate()` create a random `UUID` in the use case, before saving, so the aggregate is complete before it is saved (the database does not generate ids).

## References between domains

Domains do not share entities. A domain refers to another one by an id value object only.

- `proposal` refers to an event by `conf.live.cfp.proposal.domain.EventId`, a record wrapping a `UUID`. The event domain has its own `conf.live.cfp.event.domain.EventId` record of the same shape. The two types are separate, and the proposal domain never imports the event domain. The architecture rules would allow the proposal domain to use the event `EventId` directly (see [Enforcement by tests](#enforcement-by-tests)), so the reason for two types is an open question below.
- The existence check goes through `EventCatalog`, an outbound port of the proposal application. Its implementation is bound in `conf.live.cfp.config`, the only place that sees both domains.
- `SpeakerId` is still defined in the proposal domain. No speaker domain exists yet.
- The persistence layer stores the references as plain `UUID` columns with no foreign key.

Trade-offs: the existence check runs only at creation time. Events cannot be deleted yet, so a stored reference cannot dangle today; deleting events will need a decision about proposals that refer to them. Nothing verifies that a speaker exists (see limitations).

## Enforcement by tests

Two kinds of test guard the architecture.

- `HexagonalArchitectureTest` reads the `.java` files under `src/main/java/conf/live/cfp/proposal` and fails if a file in a layer contains a forbidden `import` line. It uses only the JDK, JUnit and AssertJ. Its root is hard-coded to the `proposal` package, so it does not cover the `event` domain.
- The tests in `src/test/java/conf/live/cfp/architecture` use ArchUnit (`archunit-junit5`, test scope, version set in `pom.xml` because the Spring Boot BOM does not manage it). They are generic over domains: `Layers` matches `conf.live.cfp.*.domain..` and the other layer patterns, so a new domain is covered without editing a rule. The rules cover:
  - dependency direction, including the rule that a domain may use another domain only through an id value object (a class named `...Id` in that domain's `domain` package), and that the layers have no cycles (`DependencyDirectionTest`);
  - framework independence, checked on bytecode, so fully qualified names and static imports are caught too (`FrameworkIndependenceTest`);
  - the shape of the ports and adapters, for example outbound ports are interfaces and controllers call only inbound ports (`PortsAndAdaptersShapeTest`);
  - visibility and placement, for example adapters are not public and `@Configuration` classes live in `config` (`VisibilityAndPlacementTest`).
- `ArchitectureRulesCanFailTest` checks that each rule fails on a deliberate violation. It compiles a small synthetic project at test time, so no violating class sits on the test classpath. A rule that has never been seen failing proves nothing.

Limits of these tests:

- `HexagonalArchitectureTest` only checks `import` lines and is still tied to `proposal`.
- The id rule checks the class name (`...Id`) and the package, not that the class is a value object.
- ArchUnit sees classes, not lambdas. The binding of `EventCatalog` in `EventCatalogConfiguration` is a lambda, so the rule that outbound port implementations live in outbound adapters does not cover it.

## Testing strategy

One test layer per hexagon layer, written before the code it covers.

| Layer | Tests | Technique |
|---|---|---|
| `domain` | `ProposalTest`, `EventTest`, `EventIdTest` | Plain unit tests of the invariants. |
| `application` | `CreateProposalServiceTest`, `CreateEventServiceTest`, `ListEventsServiceTest` | Plain unit tests with a fixed `Clock` where needed, and hand-written fakes in `src/test` (`InMemoryProposalRepository`, `InMemoryEventRepository`). The proposal service test passes a lambda as `EventCatalog`. |
| `adapter.in.web` | `ProposalControllerTest`, `EventControllerTest` | `@WebMvcTest` with `MockMvcTester` and the use cases replaced by `@MockitoBean`. Covers status codes, `Location`, response bodies and error bodies. |
| `adapter.out.persistence` | `ProposalPersistenceAdapterTest`, `EventPersistenceAdapterTest` | `@DataJpaTest` importing the adapter; saves, flushes, clears the persistence context and reloads. |
| Whole application | `CreateProposalEndToEndTest`, `CreateEventEndToEndTest`, `CfpApplicationTests` | `@SpringBootTest` with the real H2 database. The proposal test creates an event through the API first and also checks that an unknown event is refused. `CfpApplicationTests` checks that the context starts. |
| Architecture | `HexagonalArchitectureTest`, the ArchUnit tests in `architecture` | See [Enforcement by tests](#enforcement-by-tests). |

The application layer uses hand-written fake repositories (tests assert on what was stored), the web layer uses mocked use cases (tests assert on the command passed to them).

## Limitations and deliberate shortcuts

- New proposals start in `DRAFT`. `ProposalStatus` only has `DRAFT`; submitting is meant to be a later transition.
- The speaker id comes from the request body because there is no authentication. It is meant to come from the caller identity later.
- The `Location` headers returned by `POST /events` and `POST /proposals` point to `GET /events/{id}` and `GET /proposals/{id}`, which are not implemented (they answer 404). `ProposalRepository.findById` and `EventRepository.findById` exist; the event one is used by `EventCatalog`, the proposal one only by tests.
- Events cannot be updated or deleted.
- The CFP deadline is stored but not enforced: `CreateProposalService` does not compare it with the current time, so a proposal can be created after the deadline.
- Event names are not checked for uniqueness.
- There is no conference domain. A proposal refers to an event, and no speaker or conference is checked against anything (only the event existence is checked).
- `EventJpaEntity.name` has no length constraint in the schema; the 150 character limit is enforced only by the domain.
- `ListEventsService` sorts by date only, so events on the same date come back in the order the repository returns them.
- The domain message `conference id is required` in `Proposal.create` still uses the old name for the event reference. A null event id is caught by the DTO first, so an HTTP client does not see it.
- H2 in memory, schema generated by Hibernate, no migrations. Data is lost on restart. `spring-boot-h2console` is a dependency but the console is not enabled (`/h2-console` answers 404).
- `ProposalExceptionHandler` and `EventExceptionHandler` only map `MethodArgumentNotValidException` and their own domain exception. A malformed UUID, a date that is not `yyyy-MM-dd`, or malformed JSON in the body is rejected with `400` by Spring MVC, with Spring Boot's default error body instead of a `ProblemDetail`.
- The messages in `errors` come from the Bean Validation defaults and follow the JVM default locale (they were in French when checked on a machine with a French locale).
- Security, pagination and API documentation (OpenAPI) are absent.

## Open questions for the maintainers

These choices are visible in the code but no reason is recorded anywhere in the repository:

- Why a title limit of 150 and a description limit of 3000 characters, and why an event name limit of 150.
- Why the proposal domain keeps its own `EventId` instead of using the event domain's one, which the architecture rules would allow. Where the `EventId` and `SpeakerId` types go when a conference or speaker domain appears.
- Why the existence check is an outbound port bound in `conf.live.cfp.config` (as a lambda), rather than an adapter in `adapter.out`.
- Why a CFP deadline equal to the event date is accepted, while a later one is refused.
- Why `spring-boot-h2console` is on the classpath while the console is not enabled.
