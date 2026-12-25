---
name: issue-pr
description: Deliver a finished Vyctus issue - full suite, automated code review of the branch diff, push the claude/ branch, open the pull request to master with plan link, RED/GREEN step table, review result and test count, then watch CI until green.
---

# Deliver an issue as a pull request

The rules are in CLAUDE.md ("Working agreement"). Claude never merges, never pushes to master or to the
owner's branches, never force-pushes. The owner reviews and merges.

1. Full suite: `rm -rf target/surefire-reports; ./mvnw -q test; bash scripts/count-tests.sh`. It must be green.
2. Automated review, before the pull request is opened (rules and command: CLAUDE.md "Working agreement"):
   - `git fetch -q origin master`, run the review command named in CLAUDE.md;
   - work every finding by the CLAUDE.md rule (bug with a possible test -> plan step + tdd-red + tdd-green;
     bug or rule break without a possible test -> one "Fix review finding" commit; kept -> reason;
     new decision -> ask the owner);
   - after fixes: full suite (step 1) and the review again; stop when a run has no finding you would fix.
3. Push: `git push -u origin claude/<issue>-<topic>` (retry network errors up to 4 times).
4. List the commits: `git log --oneline origin/master..HEAD`.
5. Write the PR body to a file:
   - one sentence on what the issue delivers
   - `Plan: [docs/plans/<issue>-<topic>.md](https://github.com/BaburSomer/vyctus/blob/claude/<issue>-<topic>/docs/plans/<issue>-<topic>.md)` with the accepted decisions
   - `## Steps`: table `| Step | RED | GREEN |` with the short shas; steps without RED say why
   - `## Automated review`: the command, one line per run ("run 1: <n> findings, run 2: <m> ..."), then every finding of
     all runs as "fixed in <sha>" or "not fixed: <reason>"; "no findings" when the first run was clean
   - `## Tests`: "<n> tests, <f> failures, <e> errors, <s> skipped (before: <m>)"
   - `Closes #<issue>`
   - the PR attribution lines of the session
6. Open it: `gh api repos/BaburSomer/vyctus/pulls -f title="<Topic> - #<issue>" -f head=claude/<issue>-<topic> -f base=master -F body=@<file>`.
7. Subscribe to the PR activity and tell the owner the PR link and the test count.
8. CI ("Maven tests", `.github/workflows/ci.yml`) red: find the root cause, fix it with a new commit on the
   branch (never skip or disable a test), run step 2 on the branch again, push, update the PR's
   `## Automated review` section, report. Green: tell the owner it is ready to merge.
9. After the merge: close follow-up issues only when the owner asked for it; update the project memory.
