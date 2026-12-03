$env:TVBROWSE_KEYSTORE_PATH = "C:\Users\azmaa\tvbrowse-release.jks"
$env:TVBROWSE_KEYSTORE_PASSWORD = "SesNetReleaseKey2026!"
$env:TVBROWSE_KEY_ALIAS = "tvbrowse"
$env:TVBROWSE_KEY_PASSWORD = "SesNetReleaseKey2026!"

Write-Host "Cleaning old release APKs..."
$releaseDir = "app/build/outputs/apk/release"
if (Test-Path $releaseDir) {
    Remove-Item "$releaseDir/*.apk", "$releaseDir/*.sha256" -Force -ErrorAction SilentlyContinue
}

Write-Host "Assembling signed release APK..."
./gradlew assembleRelease --no-configuration-cache

$releaseApk = "$releaseDir/app-release.apk"
$versionName = (Select-String -Path "app/build.gradle.kts" -Pattern 'versionName\s*=\s*"([^"]+)"').Matches.Groups[1].Value
$outName = "sesnet-v$versionName.apk"

if (Test-Path $releaseApk) {
    Copy-Item $releaseApk "$releaseDir/$outName" -Force

    $hash = (Get-FileHash "$releaseDir/$outName" -Algorithm SHA256).Hash
    Set-Content -Path "$releaseDir/$outName.sha256" -Value "$hash  $outName"

    Write-Host "SUCCESS: Signed release APK generated!"
    Get-Item "$releaseDir/$outName" | Select-Object Name, Length
    Write-Host "SHA256: $hash"
} else {
    Write-Error "Release APK not found at $releaseApk"
}
