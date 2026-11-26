#!/usr/bin/env bash
set -euo pipefail

SOURCE_DIR="app/src/main/java"
MAX_LINES=300
VIOLATIONS=0

if [ ! -d "$SOURCE_DIR" ]; then
    echo "ERROR: Source directory $SOURCE_DIR not found" >&2
    exit 1
fi

while IFS= read -r file; do
    LINES=$(wc -l < "$file")
    if [ "$LINES" -gt "$MAX_LINES" ]; then
        echo "FAILED: $file has $LINES lines (max allowed $MAX_LINES)"
        VIOLATIONS=$((VIOLATIONS + 1))
    fi
done < <(find "$SOURCE_DIR" -type f -name "*.kt")

if [ "$VIOLATIONS" -eq 0 ]; then
    echo "PASS: All Kotlin source files under $MAX_LINES lines"
    exit 0
else
    echo "FAILED: Found $VIOLATIONS files exceeding $MAX_LINES lines limit"
    exit 1
fi
