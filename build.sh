#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

java_major=$(java -version 2>&1 | head -1 | sed -E 's/.*version "([0-9]+).*/\1/')
if [ "${java_major:-0}" -lt 25 ]; then
  echo "build.sh: Java 25 or newer is required (found: ${java_major:-unknown})" >&2
  exit 1
fi

./mvnw -B -q clean package
