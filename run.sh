#!/usr/bin/env bash
set -euo pipefail
script_dir="$(cd "$(dirname "$0")" && pwd)"
exec java -jar "$script_dir/target/obsi-index.jar" "$@"
