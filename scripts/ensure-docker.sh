#!/usr/bin/env bash
# Starts the Docker daemon for Testcontainers when it is not running (#48).
# Idempotent: does nothing when Docker already answers. Called on every mvn call of the cloud
# agent sessions (scripts/cloud-mavenrc.sh, #85) and by scripts/cloud-setup.sh.
set -u

SUDO=""
if [ "$(id -u)" -ne 0 ]; then
	SUDO="sudo"
fi

DAEMONS='dockerd|containerd(-shim.*)?'

# A daemon that is shutting down accepts the connection but never answers, so the check has a time limit.
docker_answers() {
	timeout 5 docker info > /dev/null 2>&1
}

# Waits up to 30 s for an answer, but only as long as a dockerd process exists.
wait_for_answer() {
	local deadline=$((SECONDS + 30))
	while [ "$SECONDS" -lt "$deadline" ] && pgrep -x dockerd > /dev/null; do
		[ -S /var/run/docker.sock ] && $SUDO chmod 666 /var/run/docker.sock
		if docker_answers; then
			return 0
		fi
		sleep 0.5
	done
	return 1
}

if docker_answers; then
	exit 0
fi

# Two Maven calls at the same moment must not kill each other's new daemon.
exec 9> /tmp/ensure-docker.lock
if ! flock -w 90 9; then
	echo "Another call is still starting Docker, see /tmp/dockerd.log." >&2
	exit 1
fi

# A living daemon may only be busy, and killing it would break a running test: give it time, never replace it.
if wait_for_answer; then
	exit 0
fi
if pgrep -x dockerd > /dev/null; then
	echo "Docker runs but does not answer. If it stays like this: pkill -9 -x dockerd, then run again." >&2
	exit 1
fi

# Leftovers of a dead daemon keep a new one from starting: stop them and wait until they are gone.
$SUDO pkill -x "$DAEMONS" > /dev/null 2>&1 || true
for _ in $(seq 1 20); do
	pgrep -x "$DAEMONS" > /dev/null || break
	sleep 0.5
done
$SUDO pkill -9 -x "$DAEMONS" > /dev/null 2>&1 || true
$SUDO rm -f /var/run/docker.pid

# Own session (setsid): an aborted Maven run must not take the daemon with it.
$SUDO sh -c 'setsid nohup dockerd > /tmp/dockerd.log 2>&1 9>&- &'
sleep 1

if wait_for_answer; then
	echo "Docker started."
	exit 0
fi

echo "Docker did not start, see /tmp/dockerd.log." >&2
exit 1
