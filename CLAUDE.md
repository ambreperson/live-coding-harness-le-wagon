# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A Call for Papers (CFP) API: an event has a name, a date and a CFP deadline, and speakers submit proposals to one event. Java 25, Spring Boot 4.1 (Spring MVC, Spring Data JPA, Bean Validation, in-memory H2), Maven. Two domains exist: `event` (`POST /events`, `GET /events`) and `proposal` (`POST /proposals`). The rest of the proposal lifecycle and other domains (speakers, conferences...) will be added next.

Everything is built test-first (red, green, refactor): write the failing test, see it fail for the right reason, then implement.

`live-coding.md` at the root is off limits: project settings (`.claude/settings.json`) deny reading, editing and Bash access to it.

## Commands

```bash
./mvnw test                                   # full suite
./mvnw test -Dtest=ProposalTest               # one class
./mvnw test -Dtest=ProposalTest#rejectsBlankTitle   # one method
./mvnw spring-boot:run                        # start the API on :8080 (H2 in memory)
```

Add `-o` to work offline once dependencies are in `~/.m2`. No linter or formatter is configured. Usage and API examples: `README.md`. Design and reasons: `ARCHITECTURE.md`.

## Architecture: hexagonal (ports and adapters), one package tree per domain

Each domain lives under `conf.live.cfp.<domain>`; `proposal` and `event` exist, both with the same layout. A new domain is a sibling package with the same layout, and domains reference each other only by id value objects (see `EventId` and `SpeakerId` in `proposal/domain`), never by sharing entities.

```
proposal/
  domain/                 pure Java: Proposal aggregate, id value objects, ProposalStatus, InvalidProposalException
  application/            use case implementations (CreateProposalService), no Spring annotations
    port/in/              use cases + commands (CreateProposalUseCase, CreateProposalCommand)
    port/out/             what the application needs (ProposalRepository, EventCatalog)
  adapter/in/web/         REST controller, request/response DTOs, @RestControllerAdvice
  adapter/out/persistence/  JPA entity, Spring Data repository, adapter implementing ProposalRepository
  config/                 composition root: the only place binding use cases to adapters
event/                    same layout: Event, EventId, CreateEventService, ListEventsService, EventRepository
config/                   cross-domain beans: Clock (TimeConfiguration), EventCatalog binding (EventCatalogConfiguration)
```

Rules that span several files and are not obvious from one of them:

- **Dependencies point inward.** `domain` and `application` import no Spring, Jakarta or Jackson. `domain` does not import `application`, `adapter` or `config`; `application` does not import `adapter` or `config`; `adapter/in` and `adapter/out` do not import each other. A domain never imports another domain's `application` or `adapter`: `proposal` checks events through its own `EventCatalog` port, which `config/EventCatalogConfiguration` binds to the event repository (the only link between the two domains).
- **Two enforcement mechanisms.** The ArchUnit tests in `src/test/java/conf/live/cfp/architecture` are generic over domains (`Layers`) and read bytecode, so a new domain is covered automatically. `HexagonalArchitectureTest` scans source `import` lines only and is still hard-coded to `src/main/java/conf/live/cfp/proposal`: extend it when adding a domain. Reasons: `ARCHITECTURE.md`.
- **Use cases are wired by hand.** `CreateProposalService` and the event services are plain classes, instantiated in their domain's `config` (`ProposalConfiguration`, `EventConfiguration`). Adapters are package-private `@Component`s. Add a new use case by declaring a `@Bean` there, not by annotating the service.
- **Domain model vs persistence model.** `ProposalJpaEntity` and `EventJpaEntity` are separate from the aggregates and mapped by hand in their persistence adapters: adding a field means touching both plus the mapper. `create(...)` enforces invariants; `restore(...)` does not validate. The proposal length limits are constants on `Proposal` reused by its JPA columns; `EventJpaEntity.name` has no length, so `Event.NAME_MAX_LENGTH` is domain-only.
- **Validation is split on purpose.** `CreateProposalRequest` and `CreateEventRequest` only check presence; business rules go in the domain and raise `InvalidProposalException` or `InvalidEventException` (mapped to `400` by `ProposalExceptionHandler` or `EventExceptionHandler`). Do not move length rules into a DTO. An unknown event is refused by `CreateProposalService` with `InvalidProposalException("event not found")`.
- **Time and ids**: inject `Clock` (bean in `config/TimeConfiguration`), ids come from `ProposalId.generate()` and `EventId.generate()`. Tests pass a fixed `Clock`. `Event` stores no creation time.
- **Two `EventId` types on purpose**: `proposal/domain/EventId` and `event/domain/EventId`. Do not merge them without reading the open question in `ARCHITECTURE.md`.
- **Speaker identity** comes from the request body (no authentication yet). `Location` headers of `POST /proposals` and `POST /events` point to `GET /proposals/{id}` and `GET /events/{id}`, which are not implemented.

Reasons and trade-offs: `ARCHITECTURE.md`.

## Testing conventions

Spring Boot 4 moved the test annotations; use these packages:

- `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` / `AutoConfigureMockMvc`
- `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest`
- `org.springframework.test.context.bean.override.mockito.MockitoBean` (not `@MockBean`)
- `MockMvcTester` (AssertJ style) for HTTP assertions

One test layer per hexagon layer: plain unit tests for `domain` and `application` (the latter against hand-written fakes in `src/test`: `InMemoryProposalRepository`, `InMemoryEventRepository`), `@WebMvcTest` with mocked use cases for the web adapter, `@DataJpaTest` importing the adapter for persistence, and `CreateProposalEndToEndTest` / `CreateEventEndToEndTest` (`@SpringBootTest`, real H2) for the full wiring.

Architecture rules are ArchUnit rules (`com.tngtech.archunit`). Each new rule needs a deliberate violation and an assertion in `ArchitectureRulesCanFailTest`, which compiles its violating classes from source at test time.

## Traps

- Adapters, DTOs, JPA entities and the config classes are package-private: their tests must sit in the same package.
- `ProposalExceptionHandler` and `EventExceptionHandler` only map `MethodArgumentNotValidException` and their own domain exception, and each is scoped to its web package (`basePackageClasses`). A malformed UUID, a date that is not `yyyy-MM-dd`, or malformed JSON gets Spring Boot's default `400` body, not a `ProblemDetail`.
- The messages under `errors` come from Bean Validation and follow the JVM locale (French on a French machine): assert on the field keys, not the text.
- `ProposalRepository.findById` has no use case yet (only tests call it). `GET /proposals/{id}` and `GET /events/{id}` answer 404.
- `EventCatalog` is bound as a lambda in `EventCatalogConfiguration`, so the ArchUnit rule on outbound port implementations does not see it.
- `spring-boot-h2console` is on the classpath but the console is not enabled (`/h2-console` answers 404).
- The first `./mvnw` run needs network access to download Maven 3.9.16 (wrapper) and dependencies.

## Claude Code setup in this repository

- A `SessionStart` hook (`.claude/hooks/run-tests.sh`, registered in `.claude/settings.json`) runs `./mvnw -B test` when a session starts (matcher `startup` only, 180 s timeout) and shows `X/Y tests passed` as a system message. It always exits 0, so a red suite does not block the session; read the message. It needs `jq`.
- `README.md`, `ARCHITECTURE.md` and this file are maintained by the `documenter` agent (`.claude/agents/documenter.md`). Invoke it after a change that affects how the project is used, built, run, tested or structured (new endpoint, domain, port or dependency, changed command, new architectural rule or decision), or when the docs look stale. Give it a short summary of what changed and why; it reads the code itself.
