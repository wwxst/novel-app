# Project-local REA launcher.
# Pins the REA 6.7.0 CLI from the local npm cache and selects the caller-supplied
# Android clients (adb from MuMu, JADX headless MCP jar, JDK 21, apktool if present).
# Usage: pwsh tools/rea.ps1 <rea command> [args...]

$ErrorActionPreference = 'Stop'

$reaScript = Join-Path $env:LOCALAPPDATA 'npm-cache\_npx\a1722018f28f9df2\node_modules\rea-agents\scripts\rea.mjs'
if (-not (Test-Path $reaScript)) { throw "REA CLI not found at $reaScript" }

$env:JAVA_HOME = 'D:\Develop\tools\jdk-21'
$env:REA_JADX_MCP_JAR = 'D:\Develop\tools\jadx-headless-mcp\jadx-headless-mcp-0.7.1-all.jar'
$env:REA_ADB_PATH = 'D:\Program Files\Netease\MuMu\nx_main\adb.exe'

$apktool = 'D:\Develop\tools\apktool\apktool.bat'
if (Test-Path $apktool) { $env:REA_APKTOOL_COMMAND = $apktool }

& node $reaScript @args
exit $LASTEXITCODE
