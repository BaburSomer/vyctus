#!/usr/bin/env bash
# Sums the Surefire results of the last test run (#49):
#   tests=<n> failures=<n> errors=<n> skipped=<n>
# Exit code 1 when a test failed or errored, or when there is no report.
set -eu

REPORTS="${1:-target/surefire-reports}"
shopt -s nullglob
files=("$REPORTS"/TEST-*.xml)
if [ ${#files[@]} -eq 0 ]; then
	echo "No Surefire reports in $REPORTS" >&2
	exit 1
fi

tests=0; failures=0; errors=0; skipped=0
for f in "${files[@]}"; do
	header=$(grep -m1 -o '<testsuite [^>]*>' "$f")
	attr() { echo "$header" | grep -o " $1=\"[0-9]*\"" | grep -o '[0-9]*'; }
	tests=$((tests + $(attr tests)))
	failures=$((failures + $(attr failures)))
	errors=$((errors + $(attr errors)))
	skipped=$((skipped + $(attr skipped)))
done

echo "tests=$tests failures=$failures errors=$errors skipped=$skipped"
[ "$failures" -eq 0 ] && [ "$errors" -eq 0 ]
