#!/usr/bin/env bash
# Starts the Docker daemon for Testcontainers when it is not running (#48).
# Idempotent: does nothing when Docker already answers. Used by the SessionStart hook
# of the cloud agent sessions and by hand when dockerd died during a session.
set -u

if docker info > /dev/null 2>&1; then
	exit 0
fi

SUDO=""
if [ "$(id -u)" -ne 0 ]; then
	SUDO="sudo"
fi

# Leftovers of a dead daemon keep a new one from starting.
$SUDO pkill dockerd > /dev/null 2>&1 || true
$SUDO pkill containerd > /dev/null 2>&1 || true
$SUDO rm -f /var/run/docker.pid

$SUDO sh -c 'nohup dockerd > /tmp/dockerd.log 2>&1 &'

for _ in $(seq 1 30); do
	if [ -S /var/run/docker.sock ]; then
		$SUDO chmod 666 /var/run/docker.sock
		if docker info > /dev/null 2>&1; then
			echo "Docker started."
			exit 0
		fi
	fi
	sleep 1
done

echo "Docker did not start within 30 s, see /tmp/dockerd.log." >&2
exit 1
