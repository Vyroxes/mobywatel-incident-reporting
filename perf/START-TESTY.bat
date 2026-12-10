@echo off
rem Uruchamia pomiary do prezentacji (ok. 1 godziny). Nie zamykaj tego okna.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0run-all.ps1" > "%~dp0last-run-console.txt" 2>&1
type "%~dp0last-run-console.txt"
pause
