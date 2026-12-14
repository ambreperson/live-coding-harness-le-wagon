# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A Call for Papers (CFP) API: speakers submit proposals to a conference. Java 25, Spring Boot 4.1 (Spring MVC, Spring Data JPA, Bean Validation, in-memory H2), Maven. Only proposal creation (`POST /proposals`) exists so far; the rest of the proposal lifecycle and other domains (speakers, conferences...) will be added next.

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

Each domain lives under `conf.live.cfp.<domain>`; `proposal` is the only one so far. A new domain is a sibling package with the same layout, and domains reference each other only by id value objects (see `ConferenceId`, `SpeakerId` in `proposal/domain`), never by sharing entities.

```
proposal/
  domain/                 pure Java: Proposal aggregate, id value objects, ProposalStatus, InvalidProposalException
  application/            use case implementations (CreateProposalService), no Spring annotations
    port/in/              use cases + commands (CreateProposalUseCase, CreateProposalCommand)
    port/out/             what the application needs (ProposalRepository)
  adapter/in/web/         REST controller, request/response DTOs, @RestControllerAdvice
  adapter/out/persistence/  JPA entity, Spring Data repository, adapter implementing ProposalRepository
  config/                 composition root: the only place binding use cases to adapters
config/                   cross-domain beans (Clock)
```

Rules that span several files and are not obvious from one of them:

- **Dependencies point inward.** `domain` and `application` import no Spring, Jakarta or Jackson. `domain` does not import `application`, `adapter` or `config`; `application` does not import `adapter` or `config`; `adapter/in` and `adapter/out` do not import each other. `HexagonalArchitectureTest` enforces this by scanning source files for forbidden `import` lines, so it only checks imports, not fully qualified names or `import static`. Its root is hard-coded to `src/main/java/conf/live/cfp/proposal` (relative to the working directory): extend it when adding a domain.
- **Use cases are wired by hand.** `CreateProposalService` is a plain class, instantiated in `proposal/config/ProposalConfiguration`. Adapters are package-private `@Component`s. Add a new use case by declaring a `@Bean` there, not by annotating the service.
- **Domain model vs persistence model.** `ProposalJpaEntity` is separate from `Proposal` and mapped by hand in `ProposalPersistenceAdapter`: adding a field means touching both plus the mapper. `Proposal.create(...)` enforces invariants and always yields `DRAFT`; `Proposal.restore(...)` does not validate. Length limits are constants on `Proposal` reused by the JPA columns.
- **Validation is split on purpose.** `CreateProposalRequest` only checks presence; business rules go in the domain and raise `InvalidProposalException` (mapped to `400` by `ProposalExceptionHandler`). Do not move length rules into the DTO.
- **Time and ids**: inject `Clock` (bean in `config/TimeConfiguration`), ids come from `ProposalId.generate()`. Tests pass a fixed `Clock`.
- **Speaker identity** comes from the request body (no authentication yet); `Location` returned by `POST /proposals` points to a `GET /proposals/{id}` that is not implemented.

Reasons and trade-offs: `ARCHITECTURE.md`.

## Testing conventions

Spring Boot 4 moved the test annotations; use these packages:

- `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` / `AutoConfigureMockMvc`
- `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest`
- `org.springframework.test.context.bean.override.mockito.MockitoBean` (not `@MockBean`)
- `MockMvcTester` (AssertJ style) for HTTP assertions

One test layer per hexagon layer: plain unit tests for `domain` and `application` (the latter against `InMemoryProposalRepository`, a hand-written fake in `src/test`), `@WebMvcTest` with a mocked use case for the web adapter, `@DataJpaTest` importing the adapter for persistence, and `CreateProposalEndToEndTest` (`@SpringBootTest`, real H2) for the full wiring.

## Traps

- Adapters, DTOs, `ProposalJpaEntity` and the config classes are package-private: their tests must sit in the same package.
- `ProposalExceptionHandler` only maps `MethodArgumentNotValidException` and `InvalidProposalException`, and is scoped to the proposal web package (`basePackageClasses`). A malformed UUID or JSON gets Spring Boot's default `400` body, not a `ProblemDetail`.
- The messages under `errors` come from Bean Validation and follow the JVM locale (French on a French machine): assert on the field keys, not the text.
- `ProposalRepository.findById` has no use case yet (only tests call it). `GET /proposals/{id}` answers 404.
- `spring-boot-h2console` is on the classpath but the console is not enabled (`/h2-console` answers 404).
- The first `./mvnw` run needs network access to download Maven 3.9.16 (wrapper) and dependencies.

## Claude Code setup in this repository

- A `SessionStart` hook (`.claude/hooks/run-tests.sh`, registered in `.claude/settings.json`) runs `./mvnw -B test` when a session starts (matcher `startup` only, 180 s timeout) and shows `X/Y tests passed` as a system message. It always exits 0, so a red suite does not block the session; read the message. It needs `jq`.
- `README.md`, `ARCHITECTURE.md` and this file are maintained by the `documenter` agent (`.claude/agents/documenter.md`). Invoke it after a change that affects how the project is used, built, run, tested or structured (new endpoint, domain, port or dependency, changed command, new architectural rule or decision), or when the docs look stale. Give it a short summary of what changed and why; it reads the code itself.
