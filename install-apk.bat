@echo off
setlocal
set "APK=%~dp0app\build\outputs\apk\debug\app-debug.apk"

if not exist "%APK%" (
    echo APK not found. Run build-apk.bat first.
    exit /b 1
)

adb install -r "%APK%"
if errorlevel 1 (
    echo.
    echo Install failed. Check that the phone is connected (adb devices) and USB debugging is on.
    exit /b 1
)
echo.
echo Installed. Open "Tok 9771" on the phone and grant the permissions it asks for.
endlocal
