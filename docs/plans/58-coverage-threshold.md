# #58 Coverage PR comment and threshold check

Issue: https://github.com/BaburSomer/vyctus/issues/58
Depends on #57 (merged): JaCoCo 0.8.16 report in the `test` phase, CI job summary table, `coverage-report` artifact.

## Goal
Keep test coverage from silently dropping: every PR shows its coverage as a comment, and CI fails below a threshold.

## Findings (master fc676c4, 437 tests)
Coverage per module (lines / branches): auth 89.3 / 63.8, common 100 / 93.8, diary 95.5 / 84.0,
localization 65.5 / 50.0, nutrition 94.6 / 85.2, total 91.7 / 79.2.
Service implementations (`*.api.service.impl`, lines / branches): auth 94.3 / 70.0, diary 94.8 / 85.0,
localization 100 / 100, nutrition 97.4 / 87.2.
Lowest classes: localization `LocaleMapperImpl` 1/19 lines (no mapper test), auth `UserMapperImpl` 33/49 lines.
CI (`.github/workflows/ci.yml`) has `permissions: contents: read`; no step writes to the PR yet.

## Proposed design
- `pom.xml`: `jacoco:check` execution in the `test` phase after `report`, with rules:
  - BUNDLE: LINE covered ratio >= 0.90, BRANCH covered ratio >= 0.75
  - PACKAGE `com.vyctus.*.api.service.impl`: LINE covered ratio >= 0.95
  A drop below fails `./mvnw test` with JaCoCo's message (package, counter, actual vs. minimum).
- CI: job permission `pull-requests: write` (checkout with `persist-credentials: false`); step "Coverage PR comment"
  (`if: always() && github.event_name == 'pull_request'`, only for PRs from this repository and not from Dependabot,
  whose token is read-only; `continue-on-error: true`) with `actions/github-script`: posts the coverage table of the job summary as one PR comment
  and updates the same comment on every push (found by a hidden marker `<!-- coverage-report -->`).
  The table is written once to a file by the existing awk step and used by both steps.
- The check lives in the profile `coverage-check`, active unless `-Dtest` is given (a single test class cannot
  meet the thresholds). It is skipped with `-DskipTests` / `-Dmaven.test.skip=true` (stale execution data), and
  prepare-agent uses `append=false`, so a run without `clean` checks only its own data.
- CLAUDE.md "Commands" and README "Test Coverage": the thresholds and that a drop fails the build; raising them is a change in pom.xml.

## Decisions (accepted 2026-12-25)
Accepted: D1 stricter option (total 90 / 75, service impl 95), D2-D5 as recommended.
D6 (new, accepted 2026-12-25): 95 % fails today in auth (94.3) and diary (94.8), so #58 adds the missing
`patchByOid` tests before the check is switched on (MealService, RoleService, UserService, UserPreferenceService:
one test that sets every patchable field and, after review run 1, one that patches with an empty input and keeps
every field). They test existing code, so there is no RED step.
After them: services auth/diary/localization 100 %, nutrition 97.4 %; total 92.8 / 82.2; 441 tests.

### Options as proposed
- D1 Thresholds: total lines 85 % / branches 70 %, service impl packages lines 90 % (recommended: about 6-9 points
  below today, so normal work passes and a real drop fails), or stricter (total 90 / 75, service impl 95),
  or only the issue's example (service impl lines 80 %).
- D2 The check runs in every `./mvnw test`, locally and in CI (recommended: same result everywhere, the agent sees
  it before pushing), or only in CI (Maven profile `-Pcoverage-check`).
- D3 PR comment with `actions/github-script` and the GITHUB_TOKEN, one comment updated in place (recommended: no
  third-party action, no secret), or a marketplace action (e.g. madrapps/jacoco-report).
- D4 The comment shows the module table and the threshold result only (recommended), or also the change against
  master (needs the master report as a baseline; possible follow-up).
- D5 Low spots found (LocaleMapperImpl, UserMapperImpl) stay out of #58 and go to a follow-up issue for tests
  (recommended), or get tests in #58.

## Testing
No RED/GREEN: build and CI configuration. Verification:
- local: `./mvnw test` passes with the thresholds; with a threshold set above today's value (temporary, not
  committed) it fails with the JaCoCo message;
- CI on the PR of #58: the job is green and the PR gets the coverage comment; a second push updates the same comment.

## Commit sequence
1. Add coverage threshold plan - #58
2. Add missing patch tests for auth and diary services - #58
3. Add JaCoCo coverage check with thresholds - #58
4. Post coverage as PR comment in CI - #58
5. Document coverage thresholds in CLAUDE.md and README - closes #58
6. Review fixes ("Fix review finding: ..."), the last one with "- closes #58"
Build configuration has no RED/GREEN pair, so steps 1-5 use plain messages, as in #57 and #48-#50.
