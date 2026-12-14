---
name: tdd
description: Applies test-driven development (red, green, refactor) to every code change in this repository (new feature, endpoint, domain rule, adapter, bug fix or refactoring). Use as soon as production code is about to be written or changed, even if the request does not mention tests or TDD. Do not use for documentation-only, configuration-only or build-only changes.
metadata:
  version: "0.1.0"
  date: "2026-12-14"
---

# Test-driven development: red, green, refactor

Production code exists only to make a failing test pass. The loop keeps each step small enough that a failure points at the last change, and leaves a suite that documents the behavior.

## The loop

Work from a short **test list** (behaviors and edge cases, one line each, written before the first test). Take the simplest item, run the loop, cross it off, add what you discover. Do not design all the tests up front.

### 1. Red: one failing test

- Write one test for one behavior, named after that behavior (`rejectsBlankTitle`, not `testCreate2`). Arrange, act, assert, with the assertion that would convince a reviewer.
- Run it and read the failure. It must fail **for the expected reason**: a missing symbol at the very start, then the assertion you wrote. A failure from a typo, a checked exception, a wrong import or a broken fixture is a bad red: fix the test and run again. A test that has never been seen failing proves nothing, because it may pass whatever the code does.
- Do not write the next test before this one is green, because two open failures make it unclear which change fixed what.

### 2. Green: the least code that passes

- Write the simplest thing that makes this test pass, even if it looks naive (return the constant, hard-code the case), because the next test then forces the general form (triangulation) and nothing unneeded gets built. When the right implementation is obvious and small, write it directly.
- Do not add behavior no test asks for: no extra parameters, branches, options or "while I am here" features. They are untested code.
- Run the whole relevant suite, not only the new test, to catch a regression the moment it appears. Green means everything is green.

### 3. Refactor: improve the design, same behavior

- Only on green. Remove duplication, rename, extract, move code to the right layer, in both production code and tests.
- Run the suite after each small change. If it goes red, undo the last change instead of debugging forward: the last change is the only suspect.
- Refactoring changes structure, never behavior. A new behavior needs a new red test first.
- Stop when the code and the tests read clearly; do not gold-plate.

## Practices that keep the loop honest

- **Test behavior, not implementation.** Assert on outputs and observable effects through the public interface. A test that breaks when you rename a private method is a liability.
- **One reason to fail per test.** One behavior, one main assertion (a group of assertions on the same result is fine).
- **Deterministic and fast.** No real clock, random value, network or ordering dependency: inject the clock and ids. A flaky test is worse than none.
- **No logic in tests.** No loops or conditionals that mirror the code under test; use literal expected values.
- **Prefer fakes to mocks** for your own outbound ports (an in-memory repository reveals behavior); keep mocks for the boundary of the layer under test, such as the use case behind a controller. Never mock the object you are testing, nor types you do not own beyond that boundary.
- **Test where the risk is.** Domain rules and edge cases with fast unit tests; adapters with the framework slice that exercises them; one end-to-end test for wiring. Do not test the framework or getters.
- **Bug fix = failing test first.** Reproduce the bug in a test, see it red, then fix.
- **Commit on green only**, ideally after each completed loop or refactor.

## Excuses to resist

| Thought | Answer |
|---|---|
| "It is too simple to test." | Simple code is cheap to test, and it is where regressions go unnoticed. |
| "I will write the tests after." | A test written after the code passes by construction and was never seen red. |
| "The test would just repeat the code." | Then it asserts the implementation. Assert the behavior the caller needs. |
| "I need the whole design first." | Let the next failing test shape one decision at a time; refactor when the design shows up. |
| "I will fix several things at once to go faster." | When it fails you will not know which change broke it. One step. |

If a test is hard to write, treat it as a design signal (too many dependencies, hidden state, wrong layer) and fix the design, not the test.

## In this repository

Order of the loop for a feature, from the inside out (this is how `POST /proposals` was built):

1. `domain`: plain unit test on the aggregate (`ProposalTest`), no Spring.
2. `application`: unit test of the use case against the hand-written `InMemoryProposalRepository` and a fixed `Clock`.
3. `adapter/out/persistence`: `@DataJpaTest` importing the adapter, with a save then reload round trip.
4. `adapter/in/web`: `@WebMvcTest` with the use case mocked, checking status, headers, body and error mapping.
5. Wiring: an end-to-end `@SpringBootTest` that is red with a missing bean until `proposal/config` binds the use case.

Facts specific to this stack:

- Run one class or method with `./mvnw -o test -Dtest=Class#method`, then the full `./mvnw -o test`. Do not pass `-q`: a passing run then prints no `Tests run:` summary, which hides the proof of green.
- A compile error because the class does not exist yet is the legitimate first red. Read the error to confirm it names the symbol you expect.
- Spring Boot 4 test annotation packages and `MockMvcTester` conventions: see `CLAUDE.md`, section Testing conventions. Architecture rules and their reasons: `ARCHITECTURE.md`.
- `HexagonalArchitectureTest` must stay green; a new domain needs its root added there.

## Reporting

When you hand work back, state the evidence: which test you saw fail and why, what made it pass, what you refactored, and the final suite result. If you did not see a test fail, say so instead of claiming the loop was followed.
