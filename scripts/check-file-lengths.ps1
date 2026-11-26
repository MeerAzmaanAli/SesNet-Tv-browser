# File Length Checker (Section 4.4, NFR-M1)
# Ensures all Kotlin source files are <= 300 lines

$ErrorActionPreference = "Stop"
$sourceDir = Join-Path $PSScriptRoot "..\app\src\main\java"

if (-not (Test-Path $sourceDir)) {
    Write-Error "Source directory not found at $sourceDir"
}

$files = Get-ChildItem -Path $sourceDir -Filter "*.kt" -Recurse
$violations = @()

foreach ($file in $files) {
    $lines = (Get-Content $file.FullName).Count
    if ($lines -gt 300) {
        $relPath = $file.FullName.Substring((Resolve-Path (Join-Path $PSScriptRoot "..")).Path.Length + 1)
        $violations += [PSCustomObject]@{
            File = $relPath
            Lines = $lines
        }
    }
}

if ($violations.Count -gt 0) {
    Write-Host "FAILED: Files exceeding 300 lines limit:" -ForegroundColor Red
    $violations | ForEach-Object {
        Write-Host "  - $($_.File): $($_.Lines) lines (max allowed 300)" -ForegroundColor Red
    }
    exit 1
} else {
    Write-Host "PASS: All Kotlin source files under 300 lines (scanned $($files.Count) files)" -ForegroundColor Green
    exit 0
}
