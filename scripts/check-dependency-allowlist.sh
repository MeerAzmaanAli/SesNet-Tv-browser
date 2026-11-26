#!/usr/bin/env bash
set -euo pipefail

ALLOWLIST="docs/dependency-allowlist.txt"
TOML="gradle/libs.versions.toml"

if [ ! -f "$ALLOWLIST" ]; then
    echo "ERROR: $ALLOWLIST not found" >&2
    exit 1
fi

VIOLATIONS=0
# Parse group and name pairs from toml
while read -r group name; do
    DEP="${group}:${name}"
    # Check against allowlist (ignoring comments and blanks)
    if ! grep -v '^[[:space:]]*#' "$ALLOWLIST" | grep -v '^[[:space:]]*$' | grep -q "$DEP"; then
        echo "FAILED: Dependency '$DEP' is not in $ALLOWLIST"
        VIOLATIONS=$((VIOLATIONS + 1))
    fi
done < <(grep -oE 'group[[:space:]]*=[[:space:]]*"[^"]+",?[[:space:]]*name[[:space:]]*=[[:space:]]*"[^"]+"' "$TOML" | \
         sed -E 's/group[[:space:]]*=[[:space:]]*"([^"]+)",?[[:space:]]*name[[:space:]]*=[[:space:]]*"([^"]+)"/\1 \2/')

if [ "$VIOLATIONS" -eq 0 ]; then
    echo "PASS: All dependencies verified against $ALLOWLIST"
    exit 0
else
    echo "FAILED: Found $VIOLATIONS unapproved dependencies"
    exit 1
fi
