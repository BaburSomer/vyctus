#!/usr/bin/env bash
# Setup of the cloud environment "Vyctus" for Claude agent sessions (#48, #85). The setup script stored in the
# environment only calls this file. Runs as root when a container is built fresh, from the folder that holds the
# repository checkouts. Its file system result is cached, its processes are not: Docker is started in the session by
# scripts/cloud-mavenrc.sh, which mvn reads on every call.
set -eu

if [ ! -d vyctus ]; then
	echo "vyctus is not checked out, nothing to set up."
	exit 0
fi

if [ ! -x /usr/lib/jvm/java-25-openjdk-amd64/bin/java ]; then
	apt-get update -q
	DEBIAN_FRONTEND=noninteractive apt-get install -y -q openjdk-25-jdk-headless
fi

cd vyctus
chmod +x mvnw

# mvn reads /etc/mavenrc on every call. The logic stays in the repository; a checkout without the file only gets a message.
cat > /etc/mavenrc <<RC
VYCTUS_SCRIPTS="$PWD/scripts"
if [ -f "\$VYCTUS_SCRIPTS/cloud-mavenrc.sh" ]; then
	. "\$VYCTUS_SCRIPTS/cloud-mavenrc.sh"
else
	echo "/etc/mavenrc: \$VYCTUS_SCRIPTS/cloud-mavenrc.sh is missing, JDK 25 and Docker are not prepared." >&2
fi
RC

# Warm the Maven cache, so that the first ./mvnw test only compiles and runs.
./mvnw -q -B -ntp -DskipTests dependency:go-offline

# Pull the Testcontainers image once; the daemon is stopped again afterwards.
# A failed pull must not stop the session: Testcontainers pulls the image itself when it is missing.
bash scripts/ensure-docker.sh && docker pull -q postgres:15.5-alpine || echo "postgres image not pulled" >&2
pkill dockerd || true
