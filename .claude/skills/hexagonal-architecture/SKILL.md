---
name: hexagonal-architecture
description: Guides where code goes and how to add it in this repository's hexagonal (ports and adapters) architecture, covering domain, use cases and ports, inbound and outbound adapters, wiring and new domains. Use whenever adding or changing a use case, endpoint, entity, repository, adapter, port or domain package, or when unsure which layer or package a piece of code belongs to, even if the request does not mention hexagonal or ports and adapters. Do not use for build-only, configuration-only or documentation-only changes.
metadata:
  version: "0.1.0"
  date: "2026-12-14"
---

# Hexagonal architecture (ports and adapters)

The business rules sit in the center and know nothing about HTTP, databases or Spring. Frameworks live at the edges and call inward through ports. This keeps the rules testable without a framework and lets an adapter be replaced without touching them. The cost is more types (port, command, mapper) per feature than a layered CRUD service: accept it, because the rules are what the project will grow on. Reasons and trade-offs in full: `ARCHITECTURE.md`.

## Where does this code go?

Ask in this order and stop at the first yes:

1. Is it a business rule or invariant (what makes a proposal valid, what a state change means)? **`domain`**.
2. Is it the orchestration of one thing a user wants done (build the aggregate, call a port, return the result)? **`application`**, one use case per class.
3. Does it name a framework or transport type (Spring, Jakarta, HTTP, JSON, JPA, SQL)? An **adapter**: `adapter/in/...` if something calls us (web), `adapter/out/...` if we call something (database).
4. Is it creating objects and binding them together? **`config`**.

If a piece of code fits two layers, it does two jobs: split it.

| Layer (under `conf.live.cfp.<domain>`) | Contains | May import |
|---|---|---|
| `domain` | aggregate, value objects, domain exception, status enums. Pure Java. | nothing outside `domain`, no framework |
| `application` | use case implementations, plain classes, no Spring annotation | `domain`, its own ports |
| `application/port/in` | use case interface + command record | `domain` |
| `application/port/out` | what the application needs (repository, clock-like services) | `domain` |
| `adapter/in/web` | controller, request and response DTOs, `@RestControllerAdvice` | `port/in`, `domain`, Spring, Jakarta |
| `adapter/out/persistence` | JPA entity, Spring Data repository, adapter implementing a `port/out` | `port/out`, `domain`, Spring, Jakarta |
| `config` | composition root: `@Bean` methods binding use cases to adapters | everything of the domain |

Dependencies point inward only: `domain` imports no other layer, `application` imports no adapter or `config`, `adapter/in` and `adapter/out` never import each other. The point is that either adapter can disappear without the center noticing.

## Recipes

Build inside-out, test first (load the `tdd` skill for the loop): domain, application, outbound adapter, inbound adapter, wiring. Use the existing `proposal` domain as the reference implementation: copy its shape instead of inventing one.

**New use case**
1. Command record and use case interface in `port/in` (the command holds domain value objects, not DTOs or framework types).
2. Implementation in `application`, constructor-injected ports, no annotation. It builds or loads the aggregate, calls it, saves through a port, returns a domain object.
3. A new `port/out` interface only if the use case needs something that does not exist yet; define it in the application's vocabulary (`save`, `findById`), not the framework's (`Page`, `Specification`, entity types).
4. Adapter changes, then a `@Bean` for the service in the domain's `config` class. A forgotten `@Bean` fails at startup, not at compile time, so the end-to-end test is what catches it.

**New outbound adapter or port implementation**: JPA entity separate from the aggregate, mapped by hand in the adapter (`toEntity`, `toDomain`), rebuilding the aggregate through `restore(...)`. Package-private. Test: `@DataJpaTest`, save, flush, clear, reload, compare field by field.

**New endpoint**: request DTO with `toCommand()`, response DTO built from the domain object, controller delegating to the use case interface only. The DTO checks presence (`@NotNull`, `@NotBlank`) so all missing fields come back together; rules stay in the domain. Map domain exceptions to HTTP in the web adapter's `@RestControllerAdvice`, never throw HTTP exceptions from `domain` or `application`.

**New field on an aggregate**: touch `create` and `restore` in the aggregate, the JPA entity, the mapper, the DTOs and the round-trip test. Length limits stay constants on the aggregate and the JPA column reuses them, so schema and rule cannot diverge.

**New domain**: a sibling package under `conf.live.cfp` with the same layout and its own `config` class. It refers to other domains by id value objects only (like `ConferenceId`, `SpeakerId`), never by sharing entities. Extend `HexagonalArchitectureTest`, whose scanned root is hard-coded to the `proposal` package, otherwise the new domain is not checked.

## Conventions and why

- **No Spring in `application`**, wired in `config`: keeps use cases framework-free and testable with plain `new`.
- **`create` versus `restore`** on the aggregate: `create` enforces invariants and the initial state; `restore` rebuilds from storage without replaying creation rules, because stored data must load even if rules tightened since.
- **Validation split**: presence in the DTO, business rules in the domain, because rules must hold whichever adapter calls the use case.
- **Time and ids at the use case edge**: inject `Clock`, generate ids in the use case, pass both to the domain; the domain never reads the system clock, so tests are deterministic.
- **Package-private adapters, DTOs, entities and config**: only ports, domain types and the service (instantiated from `config`) are public. Their tests live in the same package.
- **SOLID fit**: one use case per class (single responsibility), ports as small interfaces named for a capability (interface segregation), the application depends on abstractions it owns (dependency inversion), and a fake repository can stand in for the real one (substitution).

## Smells to refuse

- A controller calling a repository, or an entity/DTO returned from a use case.
- `@Entity`, `@Valid`, Jackson or Spring annotations on the domain; `@Service` or `@Component` on an application class.
- A business rule in a DTO, controller, mapper or JPA entity.
- A port shaped by the framework (returns `Page`, a JPA entity or `Specification`).
- One adapter importing another, or an adapter importing `config`.
- Mocking the domain in a test; use the real aggregate and a fake for your own outbound ports.

## Before finishing

Run `./mvnw -o test`: `HexagonalArchitectureTest` must stay green. It only matches `import` lines under the `proposal` root, so also check by hand that no framework type appears fully qualified or through `import static` in `domain` or `application`, and that a new domain is in the test's scan.
