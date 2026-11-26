# Master Quality Gates Runner (Section 4.11)
# Runs:
# 1. File line count check (< 300 lines)
# 2. Dependency allowlist check
# 3. Unit tests (including ArchitectureRulesTest)
# 4. Android Lint
# 5. APK size check

$ErrorActionPreference = "Stop"
$rootDir = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path
Set-Location $rootDir

Write-Host "=== TVBrowse Quality Gates ===" -ForegroundColor Cyan

# 1. File length check
Write-Host "`n[Gate 1/5] Checking file length limit (< 300 lines)..." -ForegroundColor Yellow
& "$rootDir\scripts\check-file-lengths.ps1"
if ($LASTEXITCODE -ne 0) { exit 1 }

# 2. Dependency allowlist check
Write-Host "`n[Gate 2/5] Checking dependency allowlist..." -ForegroundColor Yellow
& "$rootDir\scripts\check-dependency-allowlist.ps1"
if ($LASTEXITCODE -ne 0) { exit 1 }

# 3. Unit tests + ArchitectureRulesTest
Write-Host "`n[Gate 3/5] Running unit tests and architectural import rules..." -ForegroundColor Yellow
& "$rootDir\gradlew.bat" testDebugUnitTest --no-daemon
if ($LASTEXITCODE -ne 0) { exit 1 }

# 4. Android Lint
Write-Host "`n[Gate 4/5] Running Android Lint..." -ForegroundColor Yellow
& "$rootDir\gradlew.bat" lintDebug --no-daemon
if ($LASTEXITCODE -ne 0) { exit 1 }

# 5. APK size check
Write-Host "`n[Gate 5/5] Checking APK size budget..." -ForegroundColor Yellow
& "$rootDir\scripts\check-apk-size.ps1"
if ($LASTEXITCODE -ne 0) { exit 1 }

Write-Host "`n==================================" -ForegroundColor Green
Write-Host "ALL GATES PASSED SUCCESSFULLY!" -ForegroundColor Green
Write-Host "==================================" -ForegroundColor Green
