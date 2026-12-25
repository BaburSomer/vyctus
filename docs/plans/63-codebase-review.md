# #63 One-time review of existing bugs in the code base

Issue: https://github.com/BaburSomer/vyctus/issues/63

## Goal
List the bugs that already exist in the production code once. No code changes in this issue.

## Approach
- Review of all of `src/main` (auth, common, diary, localization, nutrition, recipe, migrations, configuration):
  `/code-review medium --include-nits --include-pre-existing --max-findings all src/main`, plus a manual read.
- Findings that can be shown at runtime are checked with a throwaway integration test against PostgreSQL 15.5
  (real services, Testcontainers). The test is not committed; a fix issue writes its own RED test.
- Result: [docs/reviews/2026-12-25-codebase-review.md](../reviews/2026-12-25-codebase-review.md) with file, line,
  summary and severity.

## Decisions
None open for the review itself; the issue fixes scope and output. The owner decides per finding afterwards
(fix in a follow-up issue, accept, or drop); the answers go into the "Decision" column of the report.

## Testing
No RED/GREEN: documentation only. The full suite must stay green.

## Commit sequence
1. Add codebase review plan - #63
2. Add codebase review report - closes #63
