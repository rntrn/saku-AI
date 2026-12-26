# Creates the Google Play upload key once: keys/upload.jks + keys/upload.properties.
# Both stay out of git. Back them up somewhere safe (for example a password manager).
$ErrorActionPreference = "Stop"
Set-Location (Split-Path -Parent $PSScriptRoot)
if (Test-Path "keys/upload.jks") { throw "keys/upload.jks sudah ada. Jangan dibuat ulang." }
$tools = if ($env:SAKUAI_TOOLS) { $env:SAKUAI_TOOLS } else { "D:\Android" }
$keytool = @("$tools\jdk\*\bin\keytool.exe", "$env:JAVA_HOME\bin\keytool.exe", "D:\Java\*\bin\keytool.exe") |
    ForEach-Object { Get-Item $_ -ErrorAction SilentlyContinue } | Select-Object -First 1 -ExpandProperty FullName
if (-not $keytool) { throw "keytool tidak ditemukan. Pasang JDK 17 ke atas, lalu isi JAVA_HOME." }
$password = [guid]::NewGuid().ToString("N")
New-Item -ItemType Directory -Force "keys" | Out-Null
& $keytool -genkeypair -keystore "keys/upload.jks" -storetype PKCS12 -alias upload `
    -keyalg RSA -keysize 4096 -validity 10000 -storepass $password -dname "CN=Saku AI"
if ($LASTEXITCODE -ne 0) { throw "keytool gagal." }
[IO.File]::WriteAllText("$PWD/keys/upload.properties", "storeFile=keys/upload.jks`nalias=upload`npassword=$password`n")
Write-Host "Kunci dibuat di folder keys. Cadangkan folder itu sekarang." -ForegroundColor Green
