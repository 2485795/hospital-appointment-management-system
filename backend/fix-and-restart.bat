@echo off
REM Double-click this file to nuke + rebuild + relaunch the entire HAMS backend.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0fix-and-restart.ps1"
pause
