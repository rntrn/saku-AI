# Build helper. Usage: .\build.ps1                      (debug APK)
#                      .\build.ps1 testDebugUnitTest    (unit tests)
param([string]$Task = "assembleDebug")
$tools = if ($env:SAKUAI_TOOLS) { $env:SAKUAI_TOOLS } else { "D:\Android" }
# Without D:\Android\jdk, Gradle uses JAVA_HOME or the java on PATH.
if (Test-Path "$tools\jdk") { $env:JAVA_HOME = (Get-ChildItem "$tools\jdk" -Directory | Select-Object -First 1).FullName }
$env:GRADLE_USER_HOME = "$tools\gradle-home"
# Java on Windows fails with "Unable to establish loopback connection" on some temp paths.
New-Item -ItemType Directory -Force "$tools\tmp" | Out-Null
$env:TEMP = "$tools\tmp"
$env:TMP = "$tools\tmp"
# Windows-ROOT: trust the same certificates as Windows (needed behind HTTPS inspection).
$env:JAVA_TOOL_OPTIONS = "-Djdk.net.unixdomain.tmpdir=$tools\tmp -Djavax.net.ssl.trustStoreType=Windows-ROOT"
& "$PSScriptRoot\gradlew.bat" -p $PSScriptRoot $Task
exit $LASTEXITCODE
