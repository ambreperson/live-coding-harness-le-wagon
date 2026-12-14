# Design notes: tdd skill

## Type and scope

- Type: technique (procedure to apply), with a few argued guardrails borrowed from the discipline type (see "Excuses to resist"). Classified by the cost of the main failure: skipping the red step or taking steps that are too large.
- Single file on purpose: the generic TDD loop first, repository specifics in one short section that links to `CLAUDE.md` and `ARCHITECTURE.md` instead of duplicating them.
- Language: English, like the code and the project documentation.
- Description is "what + when + limits" only; the method stays in the body.

## Origin of the repository-specific content

Taken from how `POST /proposals` was built in this repository: the inside-out order (domain, application, persistence, web, wiring), the bad red caused by a checked exception in a test, and `./mvnw -q test` printing no `Tests run:` summary on a passing run.

## Checks done

- `validate_frontmatter.py` and `lint_skill.py`: no error.
- Read against the audit checklist by the author.

## Not done (to do before wider distribution)

- Baseline without the skill (what a model does wrong on a feature request here): not run.
- Comparison with and without the skill on real requests, with a judge: not run. The skill is therefore unmeasured: it may not improve on the model alone, and may be too long for what the model already does well.
- Trigger cases (should and should not load): not run.
- No capability profile per model tier.
