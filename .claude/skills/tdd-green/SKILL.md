---
name: tdd-green
description: GREEN step of a Vyctus issue - smallest production change that passes the RED tests without touching tests, run related tests then the full suite, commit "GREEN test condition ... - #<issue>".
---

# GREEN step

The rules are in CLAUDE.md ("TDD rules", "Database and Flyway rules", "Module boundaries in the database",
"Audit fields", "Architecture tests"). This skill is the procedure.

1. Write the smallest production change that makes the RED tests pass. Follow the module layout of CLAUDE.md
   (auth is the reference): @Service + @Transactional impls with constructor injection, MapStruct mappers
   with componentModel = "spring", @Query on list/find/retrieve repository methods.
2. Never modify an existing test in this step. If a test looks wrong or contradicts the change:
   stop and ask the owner (do not disable or rewrite it on your own).
3. Schema changes only as a new migration V<highest + 1>__<snake_case>.sql; never edit an old one,
   never a cross-schema foreign key; new NOT NULL columns need a default or a backfill.
4. Run the RED test classes: `./mvnw -q test -Dtest='<Classes>'`.
5. Run the full suite and count: `rm -rf target/surefire-reports; ./mvnw -q test; bash scripts/count-tests.sh`.
   "Could not find a valid Docker environment" -> `bash scripts/ensure-docker.sh`, run again.
   Failing tests: re-run only those while fixing; the full suite again at the end.
6. Commit the production change (plus the plan, when a decision changed):
   ```
   GREEN test condition for <MODULE> <what> - #<issue>
   ```
   The last commit of the issue ends with `- closes #<issue>`; when review or CI fixes follow it, the last of
   them ends with `- closes #<issue>` (CLAUDE.md "Commit message convention"). Same trailers as tdd-red.
7. Report the result with the test count (e.g. "437 tests, 0 failures, 1 skipped").
   If the next plan step has a test that already passes on its first run (no RED possible),
   commit it as one closing commit and write that into the plan; never fake a RED.
