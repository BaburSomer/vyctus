# #47 Architecture rules with ArchUnit

Issue: https://github.com/BaburSomer/vyctus/issues/47

## Goal
Turn the architecture rules of CLAUDE.md into tests, so they cannot be forgotten.

## Findings (master 1387ef3)
- Cross-module imports in main code go only to other modules' `api` packages today:
  auth -> localization (LocaleService), diary -> auth (UserService, UserDTO). No cycle.
- Every class in `api/service/impl` has `@Service`; every MapStruct mapper sets `componentModel = "spring"`
  (the compiler argument `-Amapstruct.defaultComponentModel=spring` is a second safety net).
- recipe has entities and DTOs only (no services, no repositories yet, #35).
- No violation is known yet; the first run of the rules will show it.

## Proposed design
- `com.tngtech.archunit:archunit-junit5` 1.5.1 (latest), test scope.
- `src/test/java/com/vyctus/architecture/ArchitectureRules`: the rules as `ArchRule` constants.
- `src/test/java/com/vyctus/architecture/ArchitectureTest`: `@AnalyzeClasses(packages = "com.vyctus",
  importOptions = DoNotIncludeTests)`, one `@ArchTest` per rule against the production classes.
- `src/test/java/com/vyctus/architecture/ArchitectureRulesTest` + fixture classes in
  `src/test/java/com/vyctus/architecture/fixture/...`: each rule must report a deliberate violation
  and accept a correct example (this is the RED/GREEN of the rules themselves).

## Rules
- R1 Module boundaries: a class of module X may use another module Y only through `com.vyctus.Y.api..`;
  never `com.vyctus.Y.internal..`.
- R2 `com.vyctus.common..` depends on no module; modules are free of cycles.
- R3 DTOs only: public methods of classes in `..api.service..` take and return no type from `..internal..`,
  generic type arguments included (e.g. `Optional<Food>`, `List<Meal>`).
- R4 Placement: `@Entity` and `@Embeddable` classes in `..internal.entity..`, Spring Data repositories in
  `..internal.repository..`, `@Mapper` interfaces in `..internal.mapper..`, `*DTO` classes in `..api.model..`,
  exceptions in `..api.exception..`.
- R5 Classes in `..api.service.impl..` are annotated `@Service`; `@Mapper` interfaces declare
  `componentModel = "spring"`.
- R6 Repository methods declared in a repository interface whose name starts with list, find or retrieve
  carry `@Query`. Inherited JpaRepository methods (findById, findAll, ...) are not declared there, so they are
  not affected.

## Decisions (accepted 2026-12-25)
- D1 Self-tests of the rules with fixture classes (recommended: real RED/GREEN, and proof that each rule
  can fail), or only the production test (rules written once, no RED).
- D2 R2 cycle check between modules (recommended), or only "common depends on no module".
- D3 R5 checks `componentModel = "spring"` on the annotation itself (recommended: rule stays visible in the
  source), or only that the generated `*MapperImpl` is a Spring bean.
- D4 R5 also requires `@Transactional` on service impls (all have it today) (recommended),
  or `@Service` only as in the issue.
- D5 Exceptions in other packages (R4) count as violations (recommended),
  or the placement rule covers only entities, repositories, mappers and DTOs.
- D6 A real violation found by the production test: fixed in this issue when it is a small move or
  annotation; anything larger (e.g. a design change) -> stop, ask, maybe a new issue (recommended).
- D7 A short "## Architecture tests" note in CLAUDE.md that points to ArchitectureRules and says that a new
  rule of CLAUDE.md gets an ArchUnit rule where possible (recommended).

## Steps (each RED and GREEN a separate commit)
1. RED: archunit-junit5 dependency, ArchitectureRulesTest + fixtures for R1-R6 in the package `archfixture`
   (outside com.vyctus, so no scan sees them); fails: ArchitectureRules does not exist.
   GREEN: ArchitectureRules.
2. RED: ArchitectureTest against production classes (fails only if a violation exists; otherwise it passes on
   its first run and the plan records that, as in #34 step 2d).
   GREEN: fix the violations (D6), CLAUDE.md note (D7) - closes #47.

## Result
- Step 1: RED (compile error, ArchitectureRules missing), GREEN 23/23 fixture tests.
- Step 2 had no RED: ArchitectureTest found no violation in the production classes (12/12 rules green on the
  first run), so it is committed together with the CLAUDE.md note in one closing commit.
