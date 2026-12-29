#!/usr/bin/env bash
# Starts the Docker daemon for Testcontainers when it is not running (#48).
# Idempotent: does nothing when Docker already answers. Called on every mvn call of the cloud
# agent sessions (scripts/cloud-mavenrc.sh, #85) and by scripts/cloud-setup.sh.
set -u

# A daemon that is shutting down accepts the connection but never answers, so the check has a time limit.
docker_answers() {
	timeout 5 docker info > /dev/null 2>&1
}

if docker_answers; then
	exit 0
fi

# Two Maven calls at the same moment must not kill each other's new daemon.
exec 9> /tmp/ensure-docker.lock
flock 9
if docker_answers; then
	exit 0
fi

SUDO=""
if [ "$(id -u)" -ne 0 ]; then
	SUDO="sudo"
fi

# Leftovers of a dead daemon keep a new one from starting: stop them and wait until they are gone.
$SUDO pkill -x dockerd > /dev/null 2>&1 || true
$SUDO pkill -x containerd > /dev/null 2>&1 || true
for _ in $(seq 1 20); do
	pgrep -x 'dockerd|containerd' > /dev/null || break
	sleep 0.5
done
$SUDO pkill -9 -x 'dockerd|containerd' > /dev/null 2>&1 || true
$SUDO rm -f /var/run/docker.pid

$SUDO sh -c 'nohup dockerd > /tmp/dockerd.log 2>&1 9>&- &'

deadline=$((SECONDS + 30))
while [ "$SECONDS" -lt "$deadline" ]; do
	if [ -S /var/run/docker.sock ]; then
		$SUDO chmod 666 /var/run/docker.sock
		if docker_answers; then
			echo "Docker started."
			exit 0
		fi
	fi
	sleep 1
done

echo "Docker did not start within 30 s, see /tmp/dockerd.log." >&2
exit 1
