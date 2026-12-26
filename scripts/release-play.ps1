# Tests, then builds the signed Google Play bundle into dist/. Publishes nothing.
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
if (-not (Test-Path "keys/upload.properties")) { throw "Jalankan dulu scripts/create-upload-key.ps1" }
foreach ($task in "testDebugUnitTest", "bundlePlay") {
    & "$root\build.ps1" $task
    if ($LASTEXITCODE -ne 0) { throw "$task gagal." }
}
$version = [regex]::Match((Get-Content "app/build.gradle.kts" -Raw), 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
New-Item -ItemType Directory -Force "dist" | Out-Null
$bundle = "dist/saku-ai-v$version-play.aab"
Copy-Item "app/build/outputs/bundle/play/app-play.aab" $bundle -Force
Write-Host "Siap diunggah ke Play Console: $bundle" -ForegroundColor Green
