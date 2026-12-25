---
name: issue-pr
description: Deliver a finished Vyctus issue - full suite, push the claude/ branch, open the pull request to master with plan link, RED/GREEN step table and test count, then watch CI until green.
---

# Deliver an issue as a pull request

The rules are in CLAUDE.md ("Working agreement"). Claude never merges, never pushes to master or to the
owner's branches, never force-pushes. The owner reviews and merges.

1. Full suite: `rm -rf target/surefire-reports; ./mvnw -q test; bash scripts/count-tests.sh`. It must be green.
2. Push: `git push -u origin claude/<issue>-<topic>` (retry network errors up to 4 times).
3. List the commits: `git log --oneline origin/master..HEAD`.
4. Write the PR body to a file:
   - one sentence on what the issue delivers
   - `Plan: [docs/plans/<issue>-<topic>.md](https://github.com/BaburSomer/vyctus/blob/claude/<issue>-<topic>/docs/plans/<issue>-<topic>.md)` with the accepted decisions
   - `## Steps`: table `| Step | RED | GREEN |` with the short shas; steps without RED say why
   - `## Tests`: "<n> tests, <f> failures, <e> errors, <s> skipped (before: <m>)"
   - `Closes #<issue>`
   - the PR attribution lines of the session
5. Open it: `gh api repos/BaburSomer/vyctus/pulls -f title="<Topic> - #<issue>" -f head=claude/<issue>-<topic> -f base=master -F body=@<file>`.
6. Subscribe to the PR activity and tell the owner the PR link and the test count.
7. CI ("Maven tests", `.github/workflows/ci.yml`) red: find the root cause, fix it with a new commit on the
   branch (never skip or disable a test), push, report. Green: tell the owner it is ready to merge.
8. After the merge: close follow-up issues only when the owner asked for it; update the project memory.
