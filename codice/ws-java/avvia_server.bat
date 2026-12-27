@echo off
chcp 65001 >nul
echo === Compilazione Smart Campus WebSocket Server (Java puro + Gson) ===
javac -encoding UTF-8 -cp "lib\gson-2.11.0.jar" MiniWebSocketServer.java SmartCampusWsServer.java SensoreSimulatore.java
if errorlevel 1 (
    echo [ERRORE] Compilazione fallita. Verifica che JDK 11+ sia nel PATH.
    pause
    exit /b 1
)
echo === Avvio Server WebSocket su ws://localhost:8081 ===
REM Decommenta le 2 righe sotto per abilitare il salvataggio automatico allarmi su XAMPP:
REM set API_BASE_URL=http://localhost/smart-campus/api
REM set API_TOKEN=SMART-CAMPUS-2026-DEMO
java -cp ".;lib\gson-2.11.0.jar" SmartCampusWsServer
pause
