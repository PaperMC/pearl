#!/bin/sh
# Builds the sandbox and runs it in this terminal, from the repository's run directory.
set -eu
root="$(cd "$(dirname "$0")/.." && pwd)"
"$root/gradlew" --project-dir "$root" --console=plain :pearl-sandbox:installDist
mkdir -p "$root/run"
cd "$root/run"
exec "$root/pearl-sandbox/build/install/pearl-sandbox/bin/pearl-sandbox"
