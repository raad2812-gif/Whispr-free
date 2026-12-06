@echo off
title Whispr Free
cd /d "%~dp0"
call .venv\Scripts\activate.bat
python whispr_free.py
pause
