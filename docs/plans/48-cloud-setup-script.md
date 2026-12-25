# #48 Cloud setup script for agent sessions

Issue: https://github.com/BaburSomer/vyctus/issues/48

## Goal
A fresh cloud session can run `./mvnw test` without manual steps.

## Findings (2026-12-25)
- The session runs in the personal environment "Default" (limited network, package managers allowed,
  no setup script, no environment variables). Default applies to all repositories of the user.
- The container image has Docker (`dockerd`, `docker`) and JDK 21 as default (`JAVA_HOME` points to
  java-21); JDK 25 has to be installed (`openjdk-25-jdk-headless`) and selected.
- `dockerd` is not running when a session starts, and it dies during long sessions; so far it was started
  and restarted by hand (`pkill dockerd; dockerd &; chmod 666 /var/run/docker.sock`).
- A setup script runs as root once when a container is built fresh, before Claude starts. Its file system
  result is cached, its processes are not: a `dockerd` started there is gone in the session.
- Testcontainers pulls `postgres:15.5-alpine` on the first test run of every fresh container.

## Proposed design
1. `scripts/cloud-setup.sh` (in the repo, versioned) = the environment's setup script:
   install `openjdk-25-jdk-headless` if missing, `chmod +x mvnw`, warm the Maven cache
   (`./mvnw -q -B -DskipTests dependency:go-offline` with JDK 25), start `dockerd` briefly to pull
   `postgres:15.5-alpine`, stop it again. Idempotent, skips everything when the vyctus folder is missing.
   The same text is proposed as setup script of the environment (the user approves it on a card).
2. `scripts/ensure-docker.sh`: starts `dockerd` when `docker info` fails, waits up to 30 s, makes the socket
   usable; does nothing when Docker already runs. Called by a SessionStart hook and by Claude before a test
   run when Docker died.
3. `.claude/settings.json`: SessionStart hook -> `scripts/session-start.sh`, which acts only in cloud sessions
   (`CLAUDE_CODE_REMOTE=true`, never on a developer machine): exports JAVA_HOME (JDK 25) for the session and
   runs `scripts/ensure-docker.sh`.
4. JAVA_HOME: exported by the SessionStart hook. An environment variable JAVA_HOME is refused by the cloud
   environment (reserved name), so D2 is implemented by the hook only.
5. CLAUDE.md "Commands": how tests run in the cloud (setup script, ensure-docker.sh).

## Decisions (accepted 2026-12-25)
- D1 Environment: a new personal environment "Vyctus" with the script and JAVA_HOME, selected for this
  project in Project settings (recommended: Default stays clean for other repositories), or put both into
  Default (script guarded by `if [ -d vyctus ]`). This running session cannot switch; the next one uses it.
- D2 JAVA_HOME as environment variable (recommended; refused as reserved name, see design 4), or `update-alternatives` to make JDK 25 the default java.
- D3 Docker is started in the session by the SessionStart hook (recommended, because processes of the setup
  script do not survive), or only by Claude on demand.
- D4 Warm the caches in the setup script: Maven dependencies AND the postgres image (recommended), or Maven only.
- D5 The scripts are verified by hand (fresh run, killed dockerd, second run is a no-op), no automated test
  (recommended: shell scripts outside the Java build; CI does not use them).

## Testing
No RED/GREEN: shell scripts and configuration. Verification in this session:
- `scripts/cloud-setup.sh` runs from the parent folder twice (second run quick, no errors).
- `scripts/ensure-docker.sh` with Docker stopped -> Docker runs; with Docker running -> no-op.
- `./mvnw test` afterwards: same test count as master (437, 1 skipped).
After the merge: the next fresh session runs `./mvnw test` without manual steps (done-when of the issue).

## Commit sequence
1. Add cloud setup plan - #48
2. Add cloud setup and ensure-docker scripts with SessionStart hook - #48
3. Document cloud test runs in CLAUDE.md - closes #48
