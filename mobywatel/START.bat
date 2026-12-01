@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo Uruchamiam serwer GUIS (osobne okno)...
start "Serwer GUIS" cmd /k "node serwer-guis\server.js"
echo Uruchamiam aplikacje Expo - zeskanuj kod QR aplikacja Expo Go na telefonie.
cd app
if not exist node_modules call npm ci
npx expo start --lan
