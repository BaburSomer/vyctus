#!/usr/bin/env bash
# SessionStart hook of Claude Code (#48). Only acts in cloud sessions (CLAUDE_CODE_REMOTE=true),
# never on a developer machine: selects JDK 25 and starts Docker for Testcontainers.
set -u

if [ "${CLAUDE_CODE_REMOTE:-}" != "true" ]; then
	exit 0
fi

JDK=/usr/lib/jvm/java-25-openjdk-amd64
if [ -x "$JDK/bin/java" ] && [ -n "${CLAUDE_ENV_FILE:-}" ]; then
	echo "export JAVA_HOME=$JDK" >> "$CLAUDE_ENV_FILE"
fi

bash "$(dirname "$0")/ensure-docker.sh"
