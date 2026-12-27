@echo off
chcp 65001 >nul
echo === Avvio Simulatore Sensori Smart Campus ===
if not exist SensoreSimulatore.class (
    javac -encoding UTF-8 -cp "lib\gson-2.11.0.jar" MiniWebSocketServer.java SmartCampusWsServer.java SensoreSimulatore.java
)
java -cp ".;lib\gson-2.11.0.jar" SensoreSimulatore ws://localhost:8081
pause
