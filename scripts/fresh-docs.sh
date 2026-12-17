#!/usr/bin/env bash
# Runs the fresh-docs CLI for the fresh-docs skill.
# Uses $FRESH_DOCS_JAR if set, otherwise target/fresh-docs.jar next to this script,
# building it with the Maven wrapper on first use. Build output goes to stderr,
# so stdout only carries the command's own output.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
jar="${FRESH_DOCS_JAR:-$root/target/fresh-docs.jar}"

if [[ ! -f "$jar" ]]; then
  if [[ -n "${FRESH_DOCS_JAR:-}" || ! -x "$root/mvnw" ]]; then
    echo "fresh-docs: jar not found at $jar" >&2
    exit 1
  fi
  echo "fresh-docs: building $jar (first run)..." >&2
  (cd "$root" && ./mvnw -q -DskipTests package) >&2
fi

exec java -jar "$jar" "$@"
