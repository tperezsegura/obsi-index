#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if [ -n "${JAVA_HOME:-}" ]; then
  java_cmd="$JAVA_HOME/bin/java"
  java_source="JAVA_HOME ($JAVA_HOME)"
else
  java_cmd="$(command -v java || true)"
  java_source="PATH"
fi

if [ -z "$java_cmd" ] || [ ! -x "$java_cmd" ]; then
  echo "build.sh: no java found via $java_source; Java 25 or newer is required" >&2
  exit 1
fi

java_major=$("$java_cmd" -XshowSettings:properties -version 2>&1 \
  | sed -n -E 's/^ *java\.specification\.version = ([0-9]+).*/\1/p')
if [ "${java_major:-0}" -lt 25 ]; then
  echo "build.sh: Java 25 or newer is required; $java_cmd (from $java_source) is ${java_major:-unknown}" >&2
  exit 1
fi

./mvnw -B -q clean package
