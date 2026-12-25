#!/usr/bin/env bash
# Setup script of the cloud environment "Vyctus" for Claude agent sessions (#48).
# Runs as root when a container is built fresh, from the folder that holds the repository checkouts.
# Its file system result is cached, its processes are not: Docker is started in the session by
# scripts/ensure-docker.sh (SessionStart hook in .claude/settings.json).
set -eu

if [ ! -d vyctus ]; then
	echo "vyctus is not checked out, nothing to set up."
	exit 0
fi

JDK=/usr/lib/jvm/java-25-openjdk-amd64
if [ ! -x "$JDK/bin/java" ]; then
	apt-get update -q
	DEBIAN_FRONTEND=noninteractive apt-get install -y -q openjdk-25-jdk-headless
fi

cd vyctus
chmod +x mvnw

# Warm the Maven cache, so that the first ./mvnw test only compiles and runs.
JAVA_HOME="$JDK" ./mvnw -q -B -ntp -DskipTests dependency:go-offline

# Pull the Testcontainers image once; the daemon is stopped again afterwards.
bash scripts/ensure-docker.sh
docker pull -q postgres:15.5-alpine
pkill dockerd || true
