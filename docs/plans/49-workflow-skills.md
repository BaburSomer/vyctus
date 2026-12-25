# #49 Skills for the TDD workflow

Issue: https://github.com/BaburSomer/vyctus/issues/49

## Goal
The RED step, the GREEN step and the delivery of an issue follow the same procedure every time.
Save them as skills, so every session works the same way.

## Findings (master b302278)
- The issue was written before #46: it says "suggest the commit message". Since #46 Claude commits every
  RED and GREEN step itself on its claude/ branch, and delivers an issue as a pull request that the owner
  merges; a separate merge message is no longer written by hand (GitHub writes the merge commit).
- Repeated by hand in every issue so far: run related tests, count tests from the Surefire XML files,
  restart Docker, commit with the convention and trailers, push with retries, PR body with plan link,
  step table and test count, subscribe to the PR.
- `.claude/settings.json` exists (SessionStart hook of #48); there is no `.claude/skills/` yet.

## Proposed design
Project skills in the repository, `.claude/skills/<name>/SKILL.md` (YAML front matter `name`, `description`):
- `tdd-red`: read the plan of the issue, write the tests of one layer, run them, show that they fail for the
  expected reason (compile error for new classes is accepted), commit `RED test condition for <MODULE> <what> - #<issue>`.
- `tdd-green`: smallest production change, never touch existing tests (stop and ask), run the related tests,
  then the full suite, commit `GREEN test condition ... - #<issue>` (last one `- closes #<issue>`).
- `issue-pr` (replaces `merge-message`): full suite, push, open the PR to master with plan link, RED/GREEN step
  table, test count and `Closes #<issue>`, then watch CI.
- `issue-plan`: write docs/plans/<issue>-<topic>.md from the issue (findings, design, open decisions D1..Dn,
  steps, commit sequence), commit it on a fresh claude/<issue>-<topic> branch, ask for the decisions.
- `scripts/count-tests.sh`: sums tests/failures/errors/skipped of target/surefire-reports (used by the skills
  instead of an inline python snippet).
- The skills hold the procedure only and point to CLAUDE.md for the rules (single source of the rules).

## Decisions (accepted 2026-12-25)
- D1 Project skills in the repository under `.claude/skills/` (recommended: versioned, reviewed in PRs, every
  cloud and local session of the repo gets them), or personal account skills (only for this user, not in git).
- D2 Follow the workflow of #46: the skills commit and push themselves (recommended), instead of only
  suggesting messages as the issue text says.
- D3 `issue-pr` instead of `merge-message` (recommended: the owner merges the PR, GitHub writes the merge
  commit; the summary lives in the PR body), or keep a `merge-message` skill as well.
- D4 Add `issue-plan` for the planning step (recommended: every issue starts with it), or only the three skills
  of the issue.
- D5 Add `scripts/count-tests.sh` (recommended), or keep the count inline in the skills.

## Testing
No RED/GREEN: Markdown skills and a shell script. Verification:
- every SKILL.md has valid front matter (`name` = folder name, `description` present);
- `scripts/count-tests.sh` prints the same numbers as the full suite (437 tests, 1 skipped);
- the next issue (#50) is worked with the skills.

## Commit sequence
1. Add workflow skills plan - #49
2. Add count-tests script - #49
3. Add issue-plan, tdd-red, tdd-green and issue-pr skills - #49
4. Point CLAUDE.md to the skills - closes #49
