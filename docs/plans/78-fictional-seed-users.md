# #78 Replace the seed users with fictional sample data

Issue: https://github.com/BaburSomer/vyctus/issues/78

The old values are not repeated in this plan, in commit messages, in the pull request or in comments.

## Findings (master 7d121fd)
Tried on 2026-12-29 with throwaway copies (not committed, not pushed) on PostgreSQL 15.5.

| Place | Today |
|---|---|
| `V15__insert_initial_auth_data.sql` | names and birth dates of two seed users; roles and preferences look them up by first name |
| `docs/reviews/2026-12-25-codebase-review.md`, finding 5 | quotes a date literal of V15 |
| `UserMapperTest`, `UserPreferenceMapperTest`, `RoleRepositoryTest`, `UserPreferenceRepositoryTest`, `UserRepositoryTest` | use the same dates for test users |
| `AuditFieldsServiceIntegrationTest` | looks up a seed user by first name |
| Text of issue #71 | quotes the date literals |
| Git history | every commit of master since V15, the other branches, and 21 pull request refs |

- A new migration alone does not reach the goal: V15 stays readable in the current version of the repository.
- With a changed V15 a new database migrates completely (35 migrations). A database already in use stops at the start
  with "Migration checksum mismatch for migration version 15". After one UPDATE of the checksum in
  `flyway_schema_history` it starts normally, and its users are unchanged.
- V15 must keep one birth date with a day above 12: under PostgreSQL's default MDY such a date is rejected, and this
  is what proves the date style of #71 on every test run.
- The heights stay. They say nothing without the names, and V30 and `AuthMigrationTest` refer to them.
- Rewriting the history in a scratch copy: no commit holds the old values afterwards, but 303 of 309 commits get a new
  id. GitHub does not let anybody push the pull request refs; only GitHub Support can remove them.
- The author name in the file headers and in the commits is authorship, not seed data, and stays.

## Proposed design
- V15 inserts `Ada Example` (15.01.1980) and `Grace Example` (02.03.1985); the administrator stays as it is.
- Test users get other fictional dates; `AuditFieldsServiceIntegrationTest` finds the seed user by `created_by`.
- The review report and the text of issue #71 describe the literal instead of quoting it.
- `CLAUDE.md`: seed data, tests and documents use fictional people only; the change of V15 is noted as the single
  exception to "never edit an existing migration".

## Decisions (open)
- **D1** How the current version is cleaned:
  a) change V15 itself, a single exception to the migration rule (recommended);
  b) only a new migration that renames the users; V15 stays readable, and the new migration needs a way to find the
  rows without naming them.
- **D2** A database already in use:
  a) keeps its users; the owner runs one UPDATE of the checksum, given in the pull request (recommended);
  b) is dropped and created again by the migrations; all data in it is lost.
- **D3** Git history:
  a) rewrite it once, after this pull request and all other open ones are merged, then ask GitHub Support to remove the
  pull request refs (recommended). It needs a force-push, so an exception to the working agreement and a separate go
  before the push. Every clone must be fetched again, and commit ids in old pull requests no longer match master;
  b) leave it. The old values stay one click away in the history of V15 and in the diff of this pull request.

## Test classes
- `config/AuthMigrationTest`: shouldSeedFictionalUsers (names and birth dates of the seed users)

## Steps (each RED and GREEN a separate commit)
1. `RED test condition for AUTH fictional seed users - #78`: the new test; the existing tests get the fictional dates and
   the lookup by `created_by`, which work before and after the change.
2. `GREEN test condition for AUTH fictional seed users - closes #78`: V15, review report, `CLAUDE.md`.

Then the full suite, the start against a database migrated with the old V15, the automated review and the pull request.
The text of issue #71 is edited at the same time; the owner deletes its old revision on GitHub ("edited" menu).
With D3 a) the rewrite follows after the merge: backup, rewrite, check that no commit holds the old values, go, push.
