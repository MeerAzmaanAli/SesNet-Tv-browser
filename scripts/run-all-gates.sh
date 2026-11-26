#!/usr/bin/env bash
set -euo pipefail

echo "=== TVBrowse Quality Gates ==="

# 1. File length
echo ""
echo "[Gate 1/5] Checking file length limit (< 300 lines)..."
./scripts/check-file-lengths.sh

# 2. Dependency allowlist
echo ""
echo "[Gate 2/5] Checking dependency allowlist..."
./scripts/check-dependency-allowlist.sh

# 3. Unit tests
echo ""
echo "[Gate 3/5] Running unit tests and architectural import rules..."
./gradlew testDebugUnitTest --no-daemon

# 4. Android Lint
echo ""
echo "[Gate 4/5] Running Android Lint..."
./gradlew lintDebug --no-daemon

# 5. APK size check
echo ""
echo "[Gate 5/5] Checking APK size budget..."
./scripts/check-apk-size.sh

echo ""
echo "=================================="
echo "ALL GATES PASSED SUCCESSFULLY!"
echo "=================================="
