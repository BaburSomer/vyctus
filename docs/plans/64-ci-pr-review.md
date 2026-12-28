# #64 Run the automated code review on every PR in GitHub Actions

Issue: https://github.com/BaburSomer/vyctus/issues/64
Follow-up of #50 (decision D5, docs/plans/50-pre-merge-review.md).

## Findings (master 652e9ca)
- The only workflow is `.github/workflows/ci.yml` (tests, coverage comment). Reviews run only in Claude's own
  sessions, before the PR is opened: `/code-review medium --include-nits origin/master...HEAD` (CLAUDE.md,
  "Working agreement"). A PR that is not made by the `issue-pr` skill gets no review.
- The repository is public: workflow logs and PR comments are readable by everyone, and GitHub gives no secrets to
  runs of fork PRs. Master has no branch protection and no ruleset, so no check can block a merge today.
- `anthropics/claude-code-action@v1` runs Claude Code in a workflow. A `prompt` may be a slash command. It accepts
  `anthropic_api_key` (Claude Console, billed per token) or `claude_code_oauth_token` (from `claude setup-token`,
  valid one year, uses the Claude subscription; Pro, Max, Ultra, Team and Enterprise). With the workflow's own
  `github_token` it does not need the Claude GitHub App token.
- On a PR the action takes `CLAUDE.md` and `.claude/` from the base branch, so a PR cannot change the rules it is
  reviewed by. It refuses authors without write access and skips forks by default.
- `@v1` installs Claude Code 2.1.345; `--include-nits` needs 2.1.339 or later.
- The managed "Code Review" service of Anthropic needs no workflow, but only exists on Team and Enterprise plans.
- #50 showed that every run with `--include-nits` finds new nits (3, 8, 7, 5, 8 findings), hence its stop rule D6.
- Sources: https://code.claude.com/docs/en/github-actions, https://code.claude.com/docs/en/code-review-local,
  https://code.claude.com/docs/en/authentication, docs/security.md and docs/usage.md of the action's repository.

## Proposed design
New file `.github/workflows/review.yml`, separate from `ci.yml`, so that a failed review never turns the tests red.

Job `review` (token: `contents: read`, `pull-requests: read`; 30 minute timeout)
- skipped for draft PRs, fork PRs and Dependabot (no secrets there)
- checkout with `fetch-depth: 0` and `persist-credentials: false`
- `anthropics/claude-code-action@v1` with `github_token: ${{ github.token }}`, the secret of D1, the prompt
  `/code-review medium --include-nits origin/<base>...HEAD` and an explicit `--model` (D2)
- the final text of the review goes to the job summary and, as a file, to the next job
- no result text means a failed job, so a review that did not run is never mistaken for "no findings"

Job `comment` (token: `pull-requests: write`, no Anthropic secret, does not run Claude)
- writes the text into one PR comment with the marker `<!-- claude-review -->`, updated on every run, like the
  coverage comment of #58

Claude itself therefore holds only read access to the repository. The secret is never printed; `show_full_output`
stays off because the logs are public.

Docs: CLAUDE.md "Working agreement" and the `issue-pr` skill say what to do with the findings of the job (D5).

## Decisions (open)
- D1 Credential
  - a) (recommended) `CLAUDE_CODE_OAUTH_TOKEN`: the owner's Claude subscription, no separate bill. Reviews count
    against the plan's usage limits; the token must be renewed after one year.
  - b) `ANTHROPIC_API_KEY`: a Claude Console key, billed per token, with a spend limit set in the Console.
- D2 Model
  - a) (recommended) `claude-opus-5-6`, the model of the sessions so far, so results are comparable
    (API price $4 / $20 per million input / output tokens).
  - b) `claude-sonnet-5-6`: half the price ($2 / $10).
- D3 When it runs
  - a) (recommended) when a PR is opened, reopened or marked ready for review, and again when the label
    `claude-review` is added. The nits of #50 do not start a new round with every push.
  - b) additionally on every push to the PR.
- D4 How results are shown, and whether they block
  - a) (recommended) one PR comment, updated in place, plus the job summary. Findings never fail the job and never
    block the merge; the owner decides.
  - b) the same, but an "important" finding fails the job. Blocking the merge would also need branch protection.
  - c) job summary only, no comment.
- D5 What Claude does with the findings of the job
  - a) (recommended) as in the stop rule of #50 from run 2 on: "important" findings are fixed, nits are listed as
    "not fixed" in the PR body. The local review before the PR stays as it is.
  - b) the CI review replaces the local review.

## Owner's step
Add the secret in the repository settings, under Secrets and variables -> Actions
(https://github.com/BaburSomer/vyctus/settings/secrets/actions). The value is never pasted into a chat, an issue
or a file.
- D1 a: run `claude setup-token` locally, store the output as `CLAUDE_CODE_OAUTH_TOKEN`.
- D1 b: create a key in the Claude Console, store it as `ANTHROPIC_API_KEY`.

## Testing
No RED/GREEN: workflow and docs only, nothing the Java tests can drive. Manual verification on the PR of #64, which
runs its own version of the workflow once the secret exists:
- the job reviews the PR and the comment appears; a second run (label) updates the same comment
- the duration and the usage of the first run are written into this plan
- the full suite stays green

## Commit sequence
1. Add CI pull request review plan - #64
2. Add pull request review workflow - #64
3. Document the CI review in CLAUDE.md and the issue-pr skill - closes #64
