---
name: tdd-red
description: RED step of a Vyctus issue - write the failing tests of one layer from the plan, show the expected failure, commit "RED test condition for <MODULE> <what> - #<issue>".
---

# RED step

The rules are in CLAUDE.md ("TDD rules", "Testing conventions", "Service method naming"). This skill is the procedure.

1. Read the plan `docs/plans/<issue>-<topic>.md` and take the next step: one layer only
   (migration, entity, mapper, repository, service, ...).
2. Nothing to prepare: in cloud sessions `./mvnw` selects JDK 25 and starts Docker itself
   (CLAUDE.md "Commands").
3. Write the tests of that step, following the templates named in CLAUDE.md
   (repository: @DataJpaTest + Replace.NONE + PostgresTestConfiguration; service: Mockito, no Spring context;
   migration: @SpringBootTest + information_schema). Test names `shouldXxx` / `shouldXxxWhenYyy`, AssertJ.
   No production code in this step.
4. Run only the new or changed test classes: `./mvnw -q test -Dtest='<Class1>,<Class2>'`.
5. Show that they fail for the expected reason:
   - a missing class or method: compile error `cannot find symbol` for exactly those names (accepted RED);
   - otherwise assertion failures that name the missing behaviour.
   A failure for another reason (Docker, typo, wrong fixture) is not RED: fix the test first.
6. Commit only the tests (and fixtures):
   ```
   RED test condition for <MODULE> <what> - #<issue>

   Co-Authored-By: <model trailer of the session>
   Claude-Session: <session link>
   ```
   MODULE is AUTH, DIARY, LOCALIZATION, NUTRITION, RECIPE, COMMON or ARCHITECTURE.
7. Report in one or two lines: which tests, which failure. Then continue with tdd-green.
