# Architecture

This document explains how the CFP API is built and why. For usage and setup see [README.md](README.md); for agent-specific shortcuts see [CLAUDE.md](CLAUDE.md).

## Goals and starting point

The project was requested with Java and Spring Boot, a hexagonal (ports and adapters) architecture, SOLID principles and a strict test-driven loop (failing test first, then implementation). It started from a Spring Initializr skeleton (Java 25, Spring Boot 4.1.1, Maven).

Only proposal creation (`POST /proposals`) exists. The rest of the proposal lifecycle and other domains (speakers, conferences...) will be added feature by feature on top of the current design. Everything below describes what exists today; planned items are listed under [Limitations and deliberate shortcuts](#limitations-and-deliberate-shortcuts).

## Layout and dependency rule

Code is organised as one package tree per domain under `conf.live.cfp.<domain>`. `proposal` is the only domain so far. `conf.live.cfp.config` holds beans shared by all domains (`TimeConfiguration`, which exposes a `Clock`).

| Package (under `conf.live.cfp.proposal`) | Role | May import |
|---|---|---|
| `domain` | `Proposal` aggregate, id value objects (`ProposalId`, `ConferenceId`, `SpeakerId`), `ProposalStatus`, `InvalidProposalException`. Pure Java. | nothing from the project outside `domain`, no framework |
| `application` | Use case implementations (`CreateProposalService`). Plain classes, no Spring annotations. | `domain`, its own ports |
| `application.port.in` | What the outside can ask of the application: use case interfaces and commands (`CreateProposalUseCase`, `CreateProposalCommand`). | `domain` |
| `application.port.out` | What the application needs from the outside (`ProposalRepository`). | `domain` |
| `adapter.in.web` | REST controller, request and response DTOs, `@RestControllerAdvice`. | `application.port.in`, `domain`, Spring, Jakarta |
| `adapter.out.persistence` | JPA entity, Spring Data repository, `ProposalPersistenceAdapter` implementing `ProposalRepository`. | `application.port.out`, `domain`, Spring, Jakarta |
| `config` | Composition root: binds use cases to adapters. | everything in the domain |

The dependency rule is: dependencies point inward. `domain` and `application` import no Spring, Jakarta or Jackson. `domain` does not import `application`, `adapter` or `config`. `application` does not import `adapter` or `config`. `adapter.in` and `adapter.out` do not import each other.

Reason: the business rules and use cases can be tested and changed without a web or database framework, and either adapter can be replaced without touching them. Trade-off: every use case needs a port interface, a command and a hand-written mapping at each boundary, which is more code than a layered CRUD service for the same behaviour.

Adapters, DTOs, the JPA entity and the configuration classes are package-private. Only the ports, the domain types and `CreateProposalService` (which `config` must instantiate from another package) are public. Their tests live in the same package for that reason.

## Request flow

`POST /proposals`, from HTTP to database:

1. `ProposalController` receives the JSON body as `CreateProposalRequest`; `@Valid` checks field presence.
2. `CreateProposalRequest.toCommand()` builds a `CreateProposalCommand` with `ConferenceId` and `SpeakerId` value objects.
3. The controller calls `CreateProposalUseCase.create(...)`, implemented by `CreateProposalService`.
4. The service calls `Proposal.create(ProposalId.generate(), ..., clock.instant())`, which enforces the invariants and returns a `DRAFT` proposal.
5. The service calls `ProposalRepository.save(...)`, implemented by `ProposalPersistenceAdapter`, which maps the aggregate to `ProposalJpaEntity` and saves it through `ProposalJpaRepository`.
6. The controller maps the returned `Proposal` to `ProposalResponse` and answers `201 Created` with a `Location` header built from the current request URL plus `/{id}`.

Failures: a missing field raises `MethodArgumentNotValidException` (step 1); a broken domain rule raises `InvalidProposalException` (step 4). Both become `400` `ProblemDetail` responses in `ProposalExceptionHandler`. The handler is declared with `basePackageClasses = ProposalController.class`, so it only applies to controllers in the proposal web package.

The use case returns the domain `Proposal` to the controller, which maps it to a DTO. Trade-off: the web adapter depends on a domain type, which is allowed by the rule above, and no separate result type exists.

## Wiring of use cases

`CreateProposalService` is a plain class. It is instantiated in `proposal/config/ProposalConfiguration` through a `@Bean` method that receives the `ProposalRepository` and the `Clock`. Adapters are package-private `@Component`s found by component scanning.

Reason: this keeps `application` free of Spring annotations, which `HexagonalArchitectureTest` checks. Trade-off: each new use case needs an explicit `@Bean` declaration, and forgetting it fails at startup (no bean for the use case interface), not at compile time.

## Domain model and persistence model

`Proposal` (domain) and `ProposalJpaEntity` (persistence) are separate classes, mapped by hand in `ProposalPersistenceAdapter`. `Proposal` is immutable and has a private constructor with two factories:

- `Proposal.create(...)` enforces the invariants (ids and creation date required, title and description non-blank, trimmed, at most 150 and 3000 characters) and always yields `DRAFT`.
- `Proposal.restore(...)` rebuilds a proposal from storage without re-validating. It exists so that loading does not replay creation rules (see the Javadoc on the method).

The length limits are constants on `Proposal` (`TITLE_MAX_LENGTH`, `DESCRIPTION_MAX_LENGTH`) and the JPA column definitions reuse them, so the schema and the rule cannot diverge.

Effect of the split: the domain carries no Jakarta annotations (checked by `HexagonalArchitectureTest`), and only `ProposalJpaEntity` has the no-argument constructor that JPA needs. Trade-off: two models and a mapper to keep in sync for every field added. `ProposalPersistenceAdapterTest` compares a saved then reloaded proposal field by field, which catches a field missing from the mapping.

The database schema is generated by Hibernate (see limitations).

## Validation

Validation is split on purpose:

- The web DTO (`CreateProposalRequest`) only checks presence: `@NotNull` on the ids, `@NotBlank` on title and description. All missing fields are reported together under `errors` in the `ProblemDetail`, so a client fixes everything in one round trip.
- Business rules (trimming, length limits, required values) live in the domain. A violation raises `InvalidProposalException`, mapped to `400` with the message in `detail`. Only the first violated rule is reported, because the domain throws at the first failure.

Reason: the DTO check exists to report every missing field at once, while the rules themselves stay in the domain next to the aggregate they protect. Trade-off: a request that is both incomplete and too long is rejected in two steps.

The id value objects also reject `null` themselves (with `InvalidProposalException`).

## Time and ids

- Time: `Clock` is a bean (`Clock.systemUTC()` in `TimeConfiguration`) injected into the use case. `CreateProposalService` reads `clock.instant()` and passes the `Instant` to the domain, so the domain never reads the system time. Tests use `Clock.fixed(...)`.
- Ids: `ProposalId.generate()` creates a random `UUID` in the use case, before saving, so the aggregate is complete before it is saved (the database does not generate ids).

## References between domains

Domains do not share entities. A domain refers to another one by an id value object only: `ConferenceId` and `SpeakerId` are records wrapping a `UUID`, defined in `proposal/domain` and documented as references to objects owned by other domains. The persistence layer stores them as plain `UUID` columns with no foreign key.

Trade-off: nothing verifies that the referenced conference or speaker exists (see limitations).

## Enforcement by tests

`HexagonalArchitectureTest` reads the `.java` files under `src/main/java/conf/live/cfp/proposal` and fails if a file in a layer contains a forbidden `import` line (see the dependency rule above). No ArchUnit dependency was added; the test uses only the JDK and AssertJ.

Limits of this approach:

- It only checks `import` lines that start with the forbidden prefix. A fully qualified name used in code without an import, and `import static` lines, are not caught.
- The scanned root is hard-coded to the `proposal` package and to the path `src/main/java`, relative to the working directory. A new domain is not covered until the test is extended.
- The rule that domains reference each other only by id value objects is not tested.

## Testing strategy

One test layer per hexagon layer, written before the code it covers.

| Layer | Test | Technique |
|---|---|---|
| `domain` | `ProposalTest` | Plain unit test of the invariants. |
| `application` | `CreateProposalServiceTest` | Plain unit test with a fixed `Clock` and `InMemoryProposalRepository`, a hand-written fake in `src/test`. |
| `adapter.in.web` | `ProposalControllerTest` | `@WebMvcTest(ProposalController.class)` with `MockMvcTester` and the use case replaced by `@MockitoBean`. Covers status codes, `Location`, response body and error bodies. |
| `adapter.out.persistence` | `ProposalPersistenceAdapterTest` | `@DataJpaTest` importing the adapter; saves, flushes, clears the persistence context and reloads. |
| Whole application | `CreateProposalEndToEndTest` | `@SpringBootTest` with `@AutoConfigureMockMvc` and the real H2 database: posts a proposal, then reads it back through the `ProposalRepository` bean. |
| Whole application | `CfpApplicationTests` | `@SpringBootTest` that checks the context starts. |
| Architecture | `HexagonalArchitectureTest` | Import scanning, see above. |

The application layer uses a hand-written fake repository (tests assert on what was stored), the web layer uses a mocked use case (tests assert on the command passed to it).

## Limitations and deliberate shortcuts

- New proposals start in `DRAFT`. `ProposalStatus` only has `DRAFT`; submitting is meant to be a later transition.
- The speaker id comes from the request body because there is no authentication. It is meant to come from the caller identity later.
- The `Location` header returned by `POST /proposals` points to `GET /proposals/{id}`, which is not implemented (it answers 404). `ProposalRepository.findById` exists and is used by tests, but no use case or endpoint uses it yet.
- No check that the conference or speaker exists, no uniqueness rule and no call-for-papers deadline.
- H2 in memory, schema generated by Hibernate, no migrations. Data is lost on restart. `spring-boot-h2console` is a dependency but the console is not enabled (`/h2-console` answers 404).
- `ProposalExceptionHandler` only maps `MethodArgumentNotValidException` and `InvalidProposalException`. A malformed UUID or malformed JSON in the body is rejected with `400` by Spring MVC, with Spring Boot's default error body instead of a `ProblemDetail`.
- The messages in `errors` come from the Bean Validation defaults and follow the JVM default locale (they were in French when checked on a machine with a French locale).
- Security, pagination and API documentation (OpenAPI) are absent.

## Open questions for the maintainers

These choices are visible in the code but no reason is recorded anywhere in the repository:

- Why a title limit of 150 and a description limit of 3000 characters.
- Why `ConferenceId` and `SpeakerId` live in the proposal domain and throw `InvalidProposalException`, and where they go when a conference or speaker domain appears.
- Why `spring-boot-h2console` is on the classpath while the console is not enabled.
