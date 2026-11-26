#!/usr/bin/env bash
set -euo pipefail

OUTPUT_PATH="${1:-$HOME/tvbrowse-release.jks}"
ALIAS="${2:-tvbrowse}"

echo "=== TVBrowse Keystore Generator ==="
echo "Target output path: $OUTPUT_PATH"
echo "Key alias: $ALIAS"

if [ -f "$OUTPUT_PATH" ]; then
    echo "ERROR: Target file already exists at $OUTPUT_PATH" >&2
    exit 1
fi

echo ""
echo "Generating RSA 4096-bit keystore (valid for 10,000 days)..."

keytool -genkeypair -v \
    -keystore "$OUTPUT_PATH" \
    -alias "$ALIAS" \
    -keyalg RSA \
    -keysize 4096 \
    -validity 10000 \
    -storetype JKS

echo ""
echo "SUCCESS: Keystore generated at $OUTPUT_PATH"
echo "REMINDER: Store in two offline backup locations (docs/KEYSTORE.md)"
