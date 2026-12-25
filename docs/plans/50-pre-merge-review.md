# #50 Automated code review before merge

Issue: https://github.com/BaburSomer/vyctus/issues/50

## Goal
Before the owner reviews a pull request, an automated review checks the diff for correctness bugs and
broken CLAUDE.md rules. Claude fixes the findings, or lists the ones it did not fix with a reason.

## Findings (master 017995a)
- Since #46/#49 every issue is delivered by the `issue-pr` skill (.claude/skills/issue-pr/SKILL.md):
  full suite, push, PR, CI. There is no review step yet.
- Claude Code sessions offer the built-in `/code-review` skill: it reviews the current diff or a PR at an
  effort level (low ... max) for correctness bugs and, from medium up on most models, broken CLAUDE.md rules;
  `--comment` posts inline PR comments, `--fix` applies the findings to the working tree.
  On Opus 5.5 and later, nits (which include broken CLAUDE.md rules) and pre-existing bugs are left out below
  max unless `--include-nits` / `--include-pre-existing` is passed. Without a target it diffs against
  `origin/HEAD`, which is not set in the cloud clone.
- CI (.github/workflows/ci.yml) runs the tests only; master has no branch protection.
- ArchUnit (#47) already enforces the structural rules; the review adds what tests cannot see
  (logic errors, missing validation, wrong transaction scope, rules that are not ArchUnit rules).

## Proposed design
- `issue-pr` gets a review step between "full suite" and "push/open PR":
  `git fetch origin master`, then `/code-review medium --include-nits origin/master...HEAD`
  (explicit target; `--include-nits` so that broken CLAUDE.md rules are reported, see D2), work the findings
  as D3 says, run the review again until the stop rule (D6) is reached.
- The PR body gets a section `## Automated review`: the review command, the number of findings per run, and
  every finding as "fixed in <sha>" or "not fixed: <reason>".
- CLAUDE.md "Working agreement": one line that names the review step (done-when of the issue).
- No GitHub Actions job now (follow-up issue, see D5).

## Decisions (accepted 2026-12-25)
- D1 The review runs before the PR is opened, on the local diff; nothing is posted on GitHub
  (rejected: `--comment` after opening, inline comments under the owner's account).
- D2 `/code-review medium --include-nits` (rejected: `high`, plain `medium`, `--include-pre-existing`).
  The first review run on #50 itself showed that medium hides broken CLAUDE.md rules (graded as nits) without
  the flag; the owner confirmed the flag on 2026-12-25. Existing bugs are listed once in #63 instead.
- D3 A real bug found by the review is added to the plan and fixed with a RED/GREEN pair; an untested rule break
  is fixed in one commit `Fix review finding: <what> - #<issue>`.
- D4 Findings are reported in the PR body only (section `## Automated review`), not as PR comments.
- D6 (accepted 2026-12-25) Stop rule: all findings of run 1 are fixed; from run 2 on only "important"
  findings, nits are listed as "not fixed"; at most 3 runs. Reason: on #50 every run with --include-nits
  produced new nits (runs 1-5: 3, 8, 7, 5, 8 findings).
- D5 A GitHub Actions review job on every PR is a separate follow-up issue (#64), not part of #50.

## Testing
No RED/GREEN: skill and CLAUDE.md text only. Verification: the PR of #50 itself is delivered with the new step
(review run on its own diff, result in its `## Automated review` section).

## Commit sequence (as made)
1. 279a0a9 Add pre-merge review plan - #50
2. a3d5ea5 Add review step to the issue-pr skill - #50
3. 45015f8 Name the review step in the CLAUDE.md working agreement - closes #50
4. 54fa042 Fix review finding: pass target and --include-nits to /code-review - #50 (review run 1)
5. 0d3addd Fix review findings of the second review run - closes #50 (review run 2; message predates the
   "Fix review finding: <what>" format that this commit itself added)
6. e9ef404 Record the accepted D2 flags and the follow-up issues - closes #50
7. 62eb059 Fix review finding: single source for review rules and closing marker - closes #50 (review run 3)
8. aa3e9de Fix review finding: rules only in CLAUDE.md, review after CI fixes - closes #50 (review run 4)
9. 25b9747 Fix review finding: stop rule and one source for the review policy - closes #50 (review run 5)
10. Record the accepted stop rule D6 - closes #50
The closing markers of 3, 5 and 6 predate the rule (added in 7, widened in 8) that the last commit after a
closing commit closes again.
