@echo off
setlocal
cd /d "%~dp0"
echo ================================================
echo   ACS SSC27Official - Debug Preview APK builder
echo ================================================
echo.
where gradle >nul 2>nul
if errorlevel 1 (
  echo Gradle 9.6.0 is required and must be available on PATH.
  echo For a cloud build, use GitHub Actions instead.
  pause
  exit /b 1
)
echo Checking Gradle version...
gradle --version
echo.
echo Make sure Android SDK Platform 37.0 and Build Tools 36.0.0 are installed.
gradle --no-daemon :app:assembleDebug
if errorlevel 1 (
  echo.
  echo Build failed. Check Android SDK path, Gradle 9.6.0, JDK 17 and Bengali font placement.
  pause
  exit /b 1
)
echo.
echo Preview APK created at:
echo app\build\outputs\apk\debug\app-debug.apk
echo.
pause
