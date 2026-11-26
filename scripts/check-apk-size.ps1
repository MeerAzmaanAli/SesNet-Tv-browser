# APK Size Checker (Section 4.11, NFR-P7)
# Fails if release APK exceeds 6 MB (6,291,456 bytes)

param (
    [string]$ApkPath = ""
)

$ErrorActionPreference = "Stop"
$maxBytes = 6 * 1024 * 1024 # 6 MB

if ($ApkPath -eq "") {
    # Check release first (signed or unsigned), fallback to debug
    $releaseSigned = Join-Path $PSScriptRoot "..\app\build\outputs\apk\release\app-release.apk"
    $releaseUnsigned = Join-Path $PSScriptRoot "..\app\build\outputs\apk\release\app-release-unsigned.apk"
    $debugApk = Join-Path $PSScriptRoot "..\app\build\outputs\apk\debug\app-debug.apk"
    if (Test-Path $releaseSigned) {
        $ApkPath = $releaseSigned
    } elseif (Test-Path $releaseUnsigned) {
        $ApkPath = $releaseUnsigned
    } elseif (Test-Path $debugApk) {
        $ApkPath = $debugApk
    } else {
        Write-Host "WARN: No APK found to check size. Run assembleRelease or assembleDebug first." -ForegroundColor Yellow
        exit 0
    }
}

if (-not (Test-Path $ApkPath)) {
    Write-Error "APK not found at $ApkPath"
}

$file = Get-Item $ApkPath
$sizeBytes = $file.Length
$sizeMb = [math]::Round($sizeBytes / (1024 * 1024), 2)

Write-Host "APK: $($file.Name) Size: $sizeBytes bytes ($sizeMb MB)"

if ($sizeBytes -gt $maxBytes) {
    Write-Host "FAILED: APK size ($sizeMb MB) exceeds the 6 MB budget (NFR-P7)" -ForegroundColor Red
    exit 1
} else {
    Write-Host "PASS: APK size ($sizeMb MB) is within the 6 MB budget" -ForegroundColor Green
    exit 0
}
