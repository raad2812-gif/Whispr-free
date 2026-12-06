@echo off
title Whispr Free installer
cd /d "%~dp0"
echo === Whispr Free installer ===
echo.

set "PY="
py -3.12 --version >nul 2>&1 && set "PY=py -3.12"
if not defined PY (py -3.11 --version >nul 2>&1 && set "PY=py -3.11")
if not defined PY (py -3.13 --version >nul 2>&1 && set "PY=py -3.13")
if not defined PY (
  echo Python 3.12 not found. Installing it with winget ^(free, from python.org^)...
  winget install -e --id Python.Python.3.12 --scope user --accept-source-agreements --accept-package-agreements
  echo.
  echo Python installed. Please CLOSE this window and double-click INSTALL.bat again.
  pause
  exit /b
)

echo Using %PY%
if not exist .venv %PY% -m venv .venv || goto :fail
call .venv\Scripts\activate.bat
python -m pip install --upgrade pip >nul
echo Installing packages (a few minutes)...
pip install -r requirements.txt || goto :fail

echo Downloading the speech model (about 150 MB, one time)...
python whispr_free.py --download || goto :fail

echo Creating desktop shortcut...
powershell -NoProfile -Command "$s=(New-Object -ComObject WScript.Shell).CreateShortcut([Environment]::GetFolderPath('Desktop')+'\Whispr Free.lnk');$s.TargetPath='%~dp0START.bat';$s.WorkingDirectory='%~dp0';$s.WindowStyle=7;$s.Save()"

echo.
echo === Done! Double-click "Whispr Free" on your desktop to start. ===
echo Then hold RIGHT CTRL, speak, and let go.
pause
exit /b

:fail
echo.
echo Something went wrong. Take a screenshot of this window and send it to Claude.
pause
