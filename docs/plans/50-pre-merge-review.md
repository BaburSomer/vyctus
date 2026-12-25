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
  (explicit target; `--include-nits` so that broken CLAUDE.md rules are reported, see D2), work every finding:
  fix it with new commits on the branch, or keep it with a reason.
- The PR body gets a section `## Automated review`: effort level, number of findings, each finding as
  "fixed in <sha>" or "not fixed: <reason>".
- CLAUDE.md "Working agreement": one line that names the review step (done-when of the issue).
- No GitHub Actions job now (follow-up issue, see D5).

## Decisions (accepted 2026-12-25)
- D1 Review before the PR is opened, on the local diff (recommended: fixes land before CI and before the
  owner looks; nothing is posted on GitHub), or after opening with `--comment` (inline PR comments written
  under the owner's account).
- D2 Effort `medium` (recommended: bugs + CLAUDE.md rules, few false positives), or `high` (more findings,
  more uncertain ones, slower). Implemented as `medium --include-nits`: the first review run (on #50 itself)
  showed that medium hides CLAUDE.md rule findings without the flag.
- D3 A real bug found by the review is fixed TDD-style: RED test that shows the bug, then GREEN fix
  (recommended); a finding that is only a broken non-tested rule (naming, comment, docs) is fixed in one commit
  "Fix review finding: <what> - #<issue>".
- D4 Findings are reported in the PR body only (recommended), not as PR comments.
- D5 A GitHub Actions review job on every PR (needs an API key secret and the Claude GitHub action) becomes a
  separate follow-up issue (recommended), or is part of #50.

## Testing
No RED/GREEN: skill and CLAUDE.md text only. Verification: the PR of #50 itself is delivered with the new step
(review run on its own diff, result in its `## Automated review` section).

## Commit sequence
1. Add pre-merge review plan - #50
2. Add review step to the issue-pr skill - #50
3. Name the review step in the CLAUDE.md working agreement - closes #50
