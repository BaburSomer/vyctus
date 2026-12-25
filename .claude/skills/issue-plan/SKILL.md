---
name: issue-plan
description: Start a Vyctus GitHub issue - read it, branch from master, write docs/plans/<issue>-<topic>.md with open decisions and ask the owner before any code.
---

# Plan a Vyctus issue

The rules are in CLAUDE.md ("Plans", "Working agreement"). This skill is the procedure.

1. Read the issue: `gh api repos/BaburSomer/vyctus/issues/<n> --jq '.title,.body'`.
   If the issue text conflicts with CLAUDE.md (e.g. written before a workflow change), CLAUDE.md wins; say so in the plan.
2. Branch from the latest master:
   `git fetch -q origin master && git checkout -q -B claude/<n>-<topic> origin/master`.
3. Read the code the issue touches and the plans of related issues in docs/plans/. Collect facts, not guesses.
4. Write `docs/plans/<n>-<topic>.md` with these sections:
   - `# #<n> <title>` and the issue link
   - `## Findings (master <short sha>)`: what exists today, with file names
   - `## Proposed design`
   - `## Decisions (open)`: D1..Dn, each with the recommended option first and marked "(recommended)"
   - test classes and cases per layer, production changes
   - `## Steps (each RED and GREEN a separate commit)` / commit sequence with the exact messages
   - When there is nothing to drive with a test (build config, scripts, docs), say so under `## Testing`
     and name the manual verification instead of RED/GREEN.
5. Commit `Add <topic> plan - #<n>` (trailers as in tdd-red), push the branch (`git push -u origin claude/<n>-<topic>`).
6. Ask the owner to accept the decisions; list each Dn in one line. Write no code before the answer.
   When the answer comes, change the heading to `## Decisions (accepted <date>)` in the first commit that follows.
7. A new decision during the work: stop, ask, and update the plan in the same commit that applies it.
