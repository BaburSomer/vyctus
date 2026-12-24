# #57 Test coverage report (JaCoCo) locally and in CI

Issue: https://github.com/BaburSomer/vyctus/issues/57
Follow-up: #58 (PR comment + threshold check), not part of this issue.

## Goal
Every `./mvnw test` writes a coverage report, and every CI run shows the numbers and offers the report.

## Proposed design
- `pom.xml`: `jacoco-maven-plugin` 0.8.16 (latest, supports Java 25) with `prepare-agent` and `report`;
  `report` bound to the `test` phase, so `./mvnw test` writes `target/site/jacoco/index.html`
  (+ `jacoco.xml` for #58 and `jacoco.csv` for the CI summary).
- `lombok.config` in the project root: `lombok.addLombokGeneratedAnnotation = true`, so that JaCoCo ignores
  Lombok-generated getters, setters, builders, equals/hashCode/toString.
- CI (`.github/workflows/ci.yml`):
  - step "Coverage summary" (`if: always()` after the tests): a small shell/awk script reads `jacoco.csv` and writes
    a Markdown table to `$GITHUB_STEP_SUMMARY`: one row per module (auth, common, diary, localization, nutrition,
    recipe) plus a total row, with line % and branch %.
  - step "Upload coverage report" (`if: always()`): `actions/upload-artifact@v7`, name `coverage-report`,
    path `target/site/jacoco/`, retention 14 days.
- README: a short "Test coverage" section (where the local report is, where to find it in Actions).

## Decisions (accepted 2026-12-24)
- D1 Report in the `test` phase (recommended, matches the issue and `./mvnw test` in CLAUDE.md),
  or only in `verify`.
- D2 Exclude Lombok-generated code through `lombok.config` (recommended), or count it.
- D3 MapStruct implementations (`*MapperImpl`, generated) stay in the report (recommended: the mapper tests cover
  them and they hold real mapping logic), or are excluded.
- D4 Also exclude `VyctusApplication` (main method only) (recommended), or keep it.
- D5 CI summary per module + total, computed with awk from `jacoco.csv` (recommended, no third-party action),
  or only the total.
- D6 Upload the report on every run (recommended), or only on failure like the Surefire reports.

## Testing
This is build configuration only; there is no production code to drive with a RED test.
Verification instead of RED/GREEN:
- local: `./mvnw test` passes (same test count as master: 402, 1 skipped) and `target/site/jacoco/index.html`,
  `jacoco.xml` and `jacoco.csv` exist; Lombok methods no longer appear as uncovered.
- CI: the run summary shows the table and the artifact `coverage-report` is attached.

## Commit sequence
1. Add test coverage plan - #57
2. Add JaCoCo coverage report and lombok.config - #57
3. Show coverage summary and upload report in CI - closes #57
