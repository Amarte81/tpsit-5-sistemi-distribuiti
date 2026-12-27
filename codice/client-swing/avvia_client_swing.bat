@echo off
chcp 65001 >nul
echo === Compilazione Console Operatore Java Swing ===
javac -encoding UTF-8 -cp "..\ws-java\lib\gson-2.11.0.jar" SmartCampusSwingClient.java
if errorlevel 1 (
    echo [ERRORE] Compilazione fallita. Verifica che JDK 11+ sia installato.
    pause
    exit /b 1
)
echo === Avvio Console Swing Smart Campus ===
java -cp ".;..\ws-java\lib\gson-2.11.0.jar" SmartCampusSwingClient
pause
