#!/usr/bin/env bash
set -euo pipefail

case "$1" in
  sast)
    docker run --rm -v "$PWD/src:/src:ro" -w /src semgrep/semgrep:1.190.0 \
      semgrep scan --config p/java --metrics off --error --strict main/java
    ;;
  sca)
    docker run --rm -v "$PWD/pom.xml:/project/pom.xml:ro" aquasec/trivy:0.77.0 \
      fs --scanners vuln --include-dev-deps --severity HIGH,CRITICAL \
      --exit-code 1 --no-progress /project
    ;;
  secrets)
    docker run --rm -v "$PWD:/repo:ro" -w /repo \
      -e GIT_CONFIG_COUNT=1 -e GIT_CONFIG_KEY_0=safe.directory -e GIT_CONFIG_VALUE_0=/repo \
      zricethezav/gitleaks:v8.30.1 git --redact=100 --log-opts=--all
    ;;
  *) exit 2 ;;
esac
