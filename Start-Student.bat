@echo off
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Start-QuizAiLocal.ps1" -Action Student
if errorlevel 1 (pause & exit /b 1)
