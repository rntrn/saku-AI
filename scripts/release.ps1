# One-step release: test -> build APK -> GitHub Release -> fast-forward main.
#
#   .\scripts\release.ps1            release the version in app/build.gradle.kts
#   .\scripts\release.ps1 -DryRun    test and build only, publish nothing
#
# Needs: a clean git tree, the GitHub CLI (gh) logged in, and a "## vX.Y.Z" section in
# CHANGELOG.md for the version (it becomes the release text). Nothing is published unless
# every unit test passes and the APK is built. Run it on the PC that signed earlier
# releases, so phones can update without uninstalling (debug keys differ per PC).
param([switch]$DryRun)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root
$repo = "rntrn/saku-AI"

function Fail($message) {
    Write-Host ""
    Write-Host "GAGAL: $message" -ForegroundColor Red
    exit 1
}

function Step($message) {
    Write-Host ""
    Write-Host "== $message" -ForegroundColor Cyan
}

# Native commands do not stop the script on their own; check each exit code.
function Run($exe) {
    & $exe @args
    if ($LASTEXITCODE -ne 0) { Fail "$exe $($args -join ' ') (kode $LASTEXITCODE)" }
}

Step "Memeriksa git"
if (git status --porcelain) { Fail "Ada perubahan yang belum di-commit. Commit atau buang dulu." }
$branch = (git rev-parse --abbrev-ref HEAD).Trim()
Run git pull --ff-only
$commit = (git rev-parse HEAD).Trim()
Write-Host "Branch $branch @ $($commit.Substring(0, 7))"

Step "Membaca versi"
$gradle = Get-Content "app/build.gradle.kts" -Raw
if ($gradle -notmatch 'versionName\s*=\s*"([^"]+)"') { Fail "versionName tidak ditemukan di app/build.gradle.kts" }
$version = $Matches[1]
$tag = "v$version"
Write-Host "Versi $version (tag $tag)"

$changelog = Get-Content "CHANGELOG.md" -Raw -Encoding UTF8
$pattern = '(?ms)^## ' + [regex]::Escape($tag) + '[ \t]*\r?\n(.*?)(?=^## |\z)'
$section = [regex]::Match($changelog, $pattern)
if (-not $section.Success -or -not $section.Groups[1].Value.Trim()) {
    Fail "CHANGELOG.md belum punya bagian '## $tag'. Tulis catatan rilisnya dulu."
}
$notes = $section.Groups[1].Value.Trim()

if (-not $DryRun) {
    if (-not (Get-Command gh -ErrorAction SilentlyContinue)) { Fail "GitHub CLI (gh) belum terpasang." }
    # Windows PowerShell turns redirected stderr into errors, which "Stop" would make fatal.
    $ErrorActionPreference = "Continue"
    gh release view $tag --repo $repo *> $null
    $exists = $LASTEXITCODE -eq 0
    $ErrorActionPreference = "Stop"
    if ($exists) { Fail "Rilis $tag sudah ada. Naikkan versionName/versionCode dulu." }
}

Step "Test dan build APK"
# Same tool setup as build.ps1 when this PC keeps its JDK under D:\Android (or SAKUAI_TOOLS).
$tools = if ($env:SAKUAI_TOOLS) { $env:SAKUAI_TOOLS } else { "D:\Android" }
if (-not $env:JAVA_HOME -and (Test-Path "$tools\jdk")) {
    $env:JAVA_HOME = (Get-ChildItem "$tools\jdk" -Directory | Select-Object -First 1).FullName
}
Run "$root\gradlew.bat" -p $root testDebugUnitTest assembleDebug

$apk = "app/build/outputs/apk/debug/app-debug.apk"
if (-not (Test-Path $apk)) { Fail "APK tidak ditemukan di $apk" }
New-Item -ItemType Directory -Force "dist" | Out-Null
$named = "dist/saku-ai-$tag.apk"
Copy-Item $apk $named -Force
$size = (Get-Item $named).Length
Write-Host "APK $named ($([math]::Round($size / 1MB, 1)) MB)"

if ($DryRun) {
    Step "Selesai (DryRun): tidak ada yang dipublikasikan"
    exit 0
}

Step "Membuat rilis GitHub $tag"
$notesFile = Join-Path $env:TEMP "saku-ai-notes-$tag.md"
[IO.File]::WriteAllText($notesFile, $notes, (New-Object Text.UTF8Encoding $false))
Run gh release create $tag $named --repo $repo --target $commit --title "Saku AI $tag" --notes-file $notesFile
Remove-Item $notesFile -ErrorAction SilentlyContinue

if ($branch -ne "main") {
    Step "Memajukan main ke $branch"
    Run git fetch origin main
    Run git checkout main
    Run git pull --ff-only
    git merge --ff-only $branch
    if ($LASTEXITCODE -ne 0) {
        Run git checkout $branch
        Fail "Rilis sudah jadi, tapi main tidak bisa di-fast-forward ke $branch. Gabungkan manual."
    }
    Run git push origin main
    Run git checkout $branch
}

Step "Selesai"
Write-Host "https://github.com/$repo/releases/tag/$tag" -ForegroundColor Green
