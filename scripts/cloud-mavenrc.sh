# Read by mvn on every call in cloud agent sessions (#85): /etc/mavenrc, written by scripts/cloud-setup.sh, sets
# VYCTUS_SCRIPTS and sources this file. Selects JDK 25 and starts Docker for Testcontainers when it is not running.
# It replaces a JAVA_HOME of the caller; MAVEN_SKIP_RC=1 ./mvnw ... skips this file.
# POSIX sh only. Output goes to stderr, so that the output of Maven stays clean.

VYCTUS_JDK=/usr/lib/jvm/java-25-openjdk-amd64
if [ -x "$VYCTUS_JDK/bin/java" ]; then
	JAVA_HOME="$VYCTUS_JDK"
	export JAVA_HOME
fi

# Without Docker Maven still runs, so that compiling works.
bash "$VYCTUS_SCRIPTS/ensure-docker.sh" >&2 || true
