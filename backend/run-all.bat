@echo off
REM Convenience wrapper around run-all.ps1.
REM Double-click this file to bring the whole backend up.

powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-all.ps1"
pause
