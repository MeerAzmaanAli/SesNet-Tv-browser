# TVBrowse Release Keystore Generation Helper
# Generates a production RSA 4096-bit release keystore outside the repository (HFR-33)

param (
    [string]$OutputPath = "$HOME\tvbrowse-release.jks",
    [string]$Alias = "tvbrowse"
)

$ErrorActionPreference = "Stop"

Write-Host "=== TVBrowse Keystore Generator ===" -ForegroundColor Cyan
Write-Host "Target output path: $OutputPath"
Write-Host "Key alias: $Alias"

if (Test-Path $OutputPath) {
    Write-Error "A file already exists at $OutputPath. Aborting to prevent accidental overwriting."
}

# Locate keytool
$keytool = Get-Command keytool -ErrorAction SilentlyContinue
if (-not $keytool) {
    # Check Android Studio JBR
    $jbrKeytool = "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"
    if (Test-Path $jbrKeytool) {
        $keytoolCmd = $jbrKeytool
    } else {
        Write-Error "keytool not found in PATH or Android Studio JBR."
    }
} else {
    $keytoolCmd = $keytool.Source
}

Write-Host "`nGenerating RSA 4096-bit keystore (valid for 10,000 days)..." -ForegroundColor Yellow
Write-Host "You will be prompted for passwords and certificate identity.`n"

& $keytoolCmd -genkeypair -v `
    -keystore $OutputPath `
    -alias $Alias `
    -keyalg RSA `
    -keysize 4096 `
    -validity 10000 `
    -storetype JKS

if ($LASTEXITCODE -eq 0 -and (Test-Path $OutputPath)) {
    Write-Host "`nSUCCESS: Keystore created at $OutputPath" -ForegroundColor Green
    Write-Host "CRITICAL NEXT STEPS (HFR-33):" -ForegroundColor Yellow
    Write-Host "1. Make TWO offline backups immediately (encrypted USB + password vault)."
    Write-Host "2. DO NOT copy this keystore into the git repository."
    Write-Host "3. Refer to docs/KEYSTORE.md for signing environment variable configuration."
} else {
    Write-Error "Keystore generation failed."
}
