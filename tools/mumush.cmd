@echo off
REM Root shell on the MuMu guest, used as the device channel when adb's host-side
REM forwarding is broken. Usage: tools\mumush.cmd "<guest command>"
"D:\Program Files\Netease\MuMu\nx_main\MuMuManager.exe" sh -v 0 -c "%*"
