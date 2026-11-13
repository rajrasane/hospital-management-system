#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
bash scripts/build.sh
compiler=javac
runtime=java
if [[ -n "${JAVA_HOME:-}" ]]; then compiler="$JAVA_HOME/bin/javac"; runtime="$JAVA_HOME/bin/java"; fi
mkdir -p build/test-classes
find tests -name '*.java' -print > build/test-sources.txt
"$compiler" --release 17 -Xlint:all,-serial -encoding UTF-8 -cp build/classes -d build/test-classes @build/test-sources.txt
"$runtime" -Dhms.config=config/test-database.properties -cp 'build/classes:build/test-classes:lib/*' hms.IntegrationTest
if [[ "${1:-}" == "--gui" ]]; then
    "$runtime" -Dhms.config=config/test-database.properties -cp 'build/classes:build/test-classes:lib/*' hms.GuiSmokeTest
fi
