@echo off
REM Project-local REA launcher. Pins REA 6.7.0 from the local npm cache and the
REM caller-supplied Android clients (MuMu adb, JADX headless MCP jar, JDK 21).
setlocal
set "JAVA_HOME=D:\Develop\tools\jdk-21"
set "REA_JADX_MCP_JAR=D:\Develop\tools\jadx-headless-mcp\jadx-headless-mcp-0.7.1-all.jar"
set "REA_ADB_PATH=D:\Program Files\Netease\MuMu\nx_main\adb.exe"
if exist "D:\Develop\tools\apktool\apktool.bat" set "REA_APKTOOL_COMMAND=D:\Develop\tools\apktool\apktool.bat"
set "REA_CLI=C:\Users\ww\AppData\Local\npm-cache\_npx\a1722018f28f9df2\node_modules\rea-agents\scripts\rea.mjs"
node "%REA_CLI%" %*
exit /b %ERRORLEVEL%
