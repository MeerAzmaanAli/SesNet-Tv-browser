$env:TVBROWSE_KEYSTORE_PATH = "C:\Users\azmaa\tvbrowse-release.jks"
$env:TVBROWSE_KEYSTORE_PASSWORD = "SesNetReleaseKey2026!"
$env:TVBROWSE_KEY_ALIAS = "tvbrowse"
$env:TVBROWSE_KEY_PASSWORD = "SesNetReleaseKey2026!"

Write-Host "Assembling signed release APK..."
./gradlew assembleRelease --no-configuration-cache

$releaseDir = "app/build/outputs/apk/release"
$releaseApk = "$releaseDir/app-release.apk"

if (Test-Path $releaseApk) {
    Copy-Item $releaseApk "$releaseDir/tvbrowse-v1.0.0.apk" -Force
    Copy-Item $releaseApk "$releaseDir/sesnet-v1.0.0.apk" -Force

    $hash = (Get-FileHash "$releaseDir/tvbrowse-v1.0.0.apk" -Algorithm SHA256).Hash
    Set-Content -Path "$releaseDir/tvbrowse-v1.0.0.apk.sha256" -Value "$hash  tvbrowse-v1.0.0.apk"
    Set-Content -Path "$releaseDir/sesnet-v1.0.0.apk.sha256" -Value "$hash  sesnet-v1.0.0.apk"

    Write-Host "SUCCESS: Signed release APK generated!"
    Get-Item $releaseApk | Select-Object Name, Length
    Write-Host "SHA256: $hash"
} else {
    Write-Error "Release APK not found at $releaseApk"
}
