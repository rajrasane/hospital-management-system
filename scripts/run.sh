#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
if ! compgen -G 'lib/mysql-connector-j-*.jar' > /dev/null; then
    echo "Place MySQL Connector/J in lib/ first. See README.md." >&2
    exit 1
fi
bash scripts/build.sh
runtime=java
if [[ -n "${JAVA_HOME:-}" ]]; then runtime="$JAVA_HOME/bin/java"; fi
exec "$runtime" -cp 'build/classes:lib/*' hms.Main
