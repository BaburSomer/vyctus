---
name: issue-pr
description: Deliver a finished Vyctus issue - full suite, automated code review of the branch diff, push the claude/ branch, open the pull request to master with plan link, RED/GREEN step table, review result and test count, then watch CI until green.
---

# Deliver an issue as a pull request

The rules are in CLAUDE.md ("Working agreement"). Claude never merges, never pushes to master or to the
owner's branches, never force-pushes. The owner reviews and merges.

1. Full suite: `rm -rf target/surefire-reports; ./mvnw -q test; bash scripts/count-tests.sh`. It must be green.
2. Automated review, before the pull request is opened (rule and command: CLAUDE.md "Working agreement"):
   - `git fetch -q origin master`, then run the built-in skill with the command named in CLAUDE.md
     (today `/code-review medium --include-nits origin/master...HEAD`);
   - work every finding: a real bug -> add it to the plan as a step, then tdd-red + tdd-green, and list the
     pair in the PR's `## Steps`; an untested rule break -> one "Fix review finding" commit (CLAUDE.md
     "Commit message convention"); a finding you do not fix -> note the reason; a new decision -> ask the owner;
   - after fixes: full suite (step 1) and the review again; stop when a run has no finding you would fix;
   - closing marker: CLAUDE.md "Commit message convention" (the last fix commit closes the issue again).
3. Push: `git push -u origin claude/<issue>-<topic>` (retry network errors up to 4 times).
4. List the commits: `git log --oneline origin/master..HEAD`.
5. Write the PR body to a file:
   - one sentence on what the issue delivers
   - `Plan: [docs/plans/<issue>-<topic>.md](https://github.com/BaburSomer/vyctus/blob/claude/<issue>-<topic>/docs/plans/<issue>-<topic>.md)` with the accepted decisions
   - `## Steps`: table `| Step | RED | GREEN |` with the short shas; steps without RED say why
   - `## Automated review`: one line per run ("run 1: <n> findings, run 2: <m> ..."), then every finding of
     all runs as "fixed in <sha>" or "not fixed: <reason>"; "no findings" when the first run was clean
   - `## Tests`: "<n> tests, <f> failures, <e> errors, <s> skipped (before: <m>)"
   - `Closes #<issue>`
   - the PR attribution lines of the session
6. Open it: `gh api repos/BaburSomer/vyctus/pulls -f title="<Topic> - #<issue>" -f head=claude/<issue>-<topic> -f base=master -F body=@<file>`.
7. Subscribe to the PR activity and tell the owner the PR link and the test count.
8. CI ("Maven tests", `.github/workflows/ci.yml`) red: find the root cause, fix it with a new commit on the
   branch (never skip or disable a test), push, report. Green: tell the owner it is ready to merge.
9. After the merge: close follow-up issues only when the owner asked for it; update the project memory.
