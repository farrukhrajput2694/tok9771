@echo off
setlocal enabledelayedexpansion

rem The JAVA_HOME on this machine can be stale; pick the newest Adoptium JDK automatically.
if not defined JAVA_HOME (
    for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-*") do set "JAVA_HOME=%%D"
)
if not defined JAVA_HOME (
    for /d %%D in ("C:\Program Files\Java\jdk-*") do set "JAVA_HOME=%%D"
)
if not defined JAVA_HOME (
    echo Could not find a JDK. Install JDK 17 or newer and set JAVA_HOME.
    exit /b 1
)

echo Using JAVA_HOME=%JAVA_HOME%
call "%~dp0gradlew.bat" :app:assembleDebug --console=plain
if errorlevel 1 exit /b 1

echo.
echo APK built successfully:
echo   %~dp0app\build\outputs\apk\debug\app-debug.apk
endlocal
