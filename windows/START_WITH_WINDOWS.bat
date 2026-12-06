@echo off
rem Makes Whispr Free start automatically when you log in. Run again to undo.
set "LNK=%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup\Whispr Free.lnk"
if exist "%LNK%" (del "%LNK%" & echo Auto-start turned OFF. & pause & exit /b)
powershell -NoProfile -Command "$s=(New-Object -ComObject WScript.Shell).CreateShortcut('%LNK%');$s.TargetPath='%~dp0START.bat';$s.WorkingDirectory='%~dp0';$s.WindowStyle=7;$s.Save()"
echo Auto-start turned ON.
pause
