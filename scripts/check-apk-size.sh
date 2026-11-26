#!/usr/bin/env bash
set -euo pipefail

MAX_BYTES=$((6 * 1024 * 1024)) # 6 MB
APK_PATH="${1:-}"

if [ -z "$APK_PATH" ]; then
    if [ -f "app/build/outputs/apk/release/app-release.apk" ]; then
        APK_PATH="app/build/outputs/apk/release/app-release.apk"
    elif [ -f "app/build/outputs/apk/release/app-release-unsigned.apk" ]; then
        APK_PATH="app/build/outputs/apk/release/app-release-unsigned.apk"
    elif [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
        APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
    else
        echo "WARN: No APK found to verify size."
        exit 0
    fi
fi

if [ ! -f "$APK_PATH" ]; then
    echo "ERROR: APK not found at $APK_PATH" >&2
    exit 1
fi

SIZE_BYTES=$(wc -c < "$APK_PATH")
SIZE_MB=$(awk "BEGIN {printf \"%.2f\", $SIZE_BYTES / 1048576}")

echo "APK: $APK_PATH Size: $SIZE_BYTES bytes ($SIZE_MB MB)"

if [ "$SIZE_BYTES" -gt "$MAX_BYTES" ]; then
    echo "FAILED: APK size ($SIZE_MB MB) exceeds 6 MB limit (NFR-P7)" >&2
    exit 1
else
    echo "PASS: APK size ($SIZE_MB MB) is within 6 MB budget"
    exit 0
fi
