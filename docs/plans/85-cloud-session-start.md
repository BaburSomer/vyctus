# #85 Cloud sessions: JDK 25 and Docker are not ready at the start

Issue: https://github.com/BaburSomer/vyctus/issues/85

## Goal
In a fresh cloud session of the environment "Vyctus", `./mvnw test` runs without manual steps, also after Docker
died during the session.

## Findings (master 7d121fd, 2026-12-29)
- Reproduced in a fresh project thread: `./mvnw test-compile` fails with `release version 25 not supported`,
  `JAVA_HOME` is `/usr/lib/jvm/java-21-openjdk-amd64`, `docker info` finds no daemon.
- The setup script worked: JDK 25, the Maven cache and `postgres:15.5-alpine` are present.
- The cause is documented: "in a cloud thread in a project, none of a repository's `.claude/settings.json`
  permission rules, hooks, or `env` apply, however many repositories the project has"
  (https://code.claude.com/docs/en/settings#settings-in-cloud-sessions). So the SessionStart hook of #48 can never
  run in our threads. It runs only in a cloud session that was started directly with this one repository.
- `JAVA_HOME` cannot be an environment variable of the environment (reserved name, see #48).
- `./mvnw` starts the real `mvn`, and `mvn` reads `/etc/mavenrc` on every call, before it chooses the JDK.
  The setup script can write this file, and the environment cache keeps files.
- Prototype in this session, with `/etc/mavenrc` setting JAVA_HOME and calling `scripts/ensure-docker.sh`, and nothing
  else prepared: `./mvnw test` green (820 tests, 0 failures, 1 skipped, 56 s). After `pkill dockerd`, the next
  `./mvnw test -Dtest=LocaleRepositoryTest` started Docker itself and was green. The prototype file was removed again.
- When Docker already runs, the check costs less than 0.1 s per Maven call.
- The setup script stored in the environment is a copy of `scripts/cloud-setup.sh`, and the two already differ
  (Docker start, `|| true` after the pull).

## Proposed design
1. `scripts/cloud-mavenrc.sh` (new, POSIX sh, because `mvn` reads it with `sh`): sets JAVA_HOME to JDK 25 when that
   JDK exists, and runs `scripts/ensure-docker.sh`. A Docker problem prints its message but does not stop Maven,
   so that compiling still works.
2. `scripts/cloud-setup.sh`: additionally writes `/etc/mavenrc`, which reads `scripts/cloud-mavenrc.sh` of the
   checkout, or prints a message when that file is missing. The logic stays in the repository; a change does not need a rebuilt environment.
3. The developer PC and GitHub Actions are not affected: neither runs `cloud-setup.sh`, so neither has this file.
4. `scripts/ensure-docker.sh` becomes safe for calls on every Maven run (found while verifying: a restart directly
   after a kill hung, because the dying daemon accepts connections but does not answer): time limit for each check,
   wait until the old processes are gone, and a lock so that two Maven calls do not kill each other's daemon.
   A daemon that is alive but does not answer within 30 s is reported, never killed (review finding).
5. `CLAUDE.md` (Commands) and the skills `tdd-red` and `tdd-green` describe the new behaviour.

## Decisions (accepted 2026-12-29, all as recommended)
- D1 How JDK 25 and Docker become ready:
  a) `/etc/mavenrc`, written by the setup script (recommended: works in every kind of cloud session, needs nobody to
  remember a step, and also restarts a dead Docker);
  b) the setup script changes `/etc/profile.d/java.sh`, and the skills call `ensure-docker.sh` (Docker is still a
  manual step outside the skills).
- D2 The setup script stored in the environment:
  a) only calls `vyctus/scripts/cloud-setup.sh` (recommended: one source, no second copy that drifts);
  b) stays a full copy.
  Both need your approval once, on a card, after the merge.
- D3 The SessionStart hook (`.claude/settings.json`, `scripts/session-start.sh`):
  a) remove it (recommended: it never runs in project threads, and D1 a covers the other sessions as well);
  b) keep it as a second way.
- D4 When the issue is closed:
  a) after a new thread has run `./mvnw test` without preparation (recommended: this is the result the issue asks for;
  the pull request then says "Refs #85" and I close the issue after the check);
  b) with the merge of the pull request, as usual.

## Testing
No RED/GREEN: shell scripts, configuration and docs. Manual verification in this session:
- `scripts/cloud-setup.sh` twice from the parent folder: `/etc/mavenrc` is written, the second run changes nothing.
- With JAVA_HOME on JDK 21 and Docker stopped: `./mvnw test` is green with the same test count as master (820).
- Docker killed: the next `./mvnw test -Dtest=LocaleRepositoryTest` is green.
- Docker cannot start: `./mvnw test-compile` still succeeds and the message is visible.
- CI green (proves that GitHub Actions is not affected).

After the merge: update the environment (card), then start a new thread and run `./mvnw test` as its first command.

## Commit sequence
1. Add cloud session start plan - #85
2. Prepare JDK 25 and Docker through mavenrc in cloud sessions - #85
3. Remove the SessionStart hook - #85 (D3 a)
4. Document cloud test runs in CLAUDE.md and the skills - #85 (D4 b: closes #85)
