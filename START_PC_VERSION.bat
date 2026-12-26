@echo off
setlocal
cd /d "%~dp0"
where python >nul 2>nul
if errorlevel 1 (
  echo Python 3 is required to prepare the local font and start the PC preview.
  echo Install Python 3, then run this file again.
  pause
  exit /b 1
)
python scripts\prepare_google_sans_flex.py --output web\fonts\google_sans_flex.ttf
if errorlevel 1 (
  echo Google Sans Flex could not be downloaded. The PC edition will use the system sans-serif fallback until internet is available.
)
start "ACS SSC27Official PC" http://127.0.0.1:8765/
python -m http.server 8765 --directory web
