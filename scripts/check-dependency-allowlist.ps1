# Dependency Allowlist Validator
# Reads docs/dependency-allowlist.txt and checks gradle/libs.versions.toml

$ErrorActionPreference = "Stop"
$allowlistPath = Join-Path $PSScriptRoot "..\docs\dependency-allowlist.txt"
$tomlPath = Join-Path $PSScriptRoot "..\gradle\libs.versions.toml"

if (-not (Test-Path $allowlistPath)) {
    Write-Error "Allowlist file not found at $allowlistPath"
}
if (-not (Test-Path $tomlPath)) {
    Write-Error "TOML file not found at $tomlPath"
}

$allowlist = Get-Content $allowlistPath | 
    Where-Object { $_.Trim() -ne "" -and -not $_.Trim().StartsWith("#") } | 
    ForEach-Object { $_.Trim().ToLower() }

$tomlContent = Get-Content $tomlPath -Raw

# Extract group:name from [libraries] section
$pattern = '(?m)^\s*[\w-]+\s*=\s*\{\s*group\s*=\s*"([^"]+)",\s*name\s*=\s*"([^"]+)"'
$matches = [regex]::Matches($tomlContent, $pattern)

$violations = @()
foreach ($m in $matches) {
    $group = $m.Groups[1].Value.Trim().ToLower()
    $name = $m.Groups[2].Value.Trim().ToLower()
    $dep = "$group`:$name"
    
    # Check if this dep or group is in allowlist
    $allowed = $false
    foreach ($item in $allowlist) {
        if ($item -eq $dep -or $dep.StartsWith($item)) {
            $allowed = $true
            break
        }
    }
    
    if (-not $allowed) {
        $violations += $dep
    }
}

if ($violations.Count -gt 0) {
    Write-Host "FAILED: Found dependencies not in docs/dependency-allowlist.txt:" -ForegroundColor Red
    $violations | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    exit 1
} else {
    Write-Host "PASS: All dependencies verified against docs/dependency-allowlist.txt" -ForegroundColor Green
    exit 0
}
