@echo off
title ScreenCast USB Mirror
set PATH=%PATH%;C:\Users\Saif\AppData\Local\Android\Sdk\platform-tools

echo ================================
echo    SCREENCAST USB MIRROR
echo ================================
echo.
echo [*] Setting up ADB tunnels...
adb forward tcp:6000 tcp:6000
echo [OK] Video tunnel ready!
echo.
echo [!] On your phone:
echo     1. Open ScreenCast app
echo     2. Tap START
echo     3. Allow permission
echo.
pause
echo [*] Launching mirror...
mirror.exe
pause