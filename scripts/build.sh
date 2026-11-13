#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
compiler=javac
if [[ -n "${JAVA_HOME:-}" ]]; then compiler="$JAVA_HOME/bin/javac"; fi
mkdir -p build/classes
find src -name '*.java' -print > build/sources.txt
"$compiler" --release 17 -Xlint:all,-serial -encoding UTF-8 -d build/classes @build/sources.txt
echo "Build successful."
