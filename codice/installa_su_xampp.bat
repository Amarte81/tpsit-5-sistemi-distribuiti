@echo off
chcp 65001 >nul
setlocal

set "XAMPP_HTDOCS=C:\xampp\htdocs"
if not exist "%XAMPP_HTDOCS%" (
    echo [ERRORE] Cartella %XAMPP_HTDOCS% non trovata.
    echo Verifica che XAMPP sia installato in C:\xampp oppure modifica XAMPP_HTDOCS nello script.
    pause
    exit /b 1
)

set "DEST=%XAMPP_HTDOCS%\smart-campus"
echo === Installazione rapida Smart Campus in %DEST% ===

mkdir "%DEST%\api" 2>nul
mkdir "%DEST%\web" 2>nul

xcopy /Y /Q "%~dp0api-php\*.php" "%DEST%\api\" >nul
xcopy /Y /Q "%~dp0client-web\*.*" "%DEST%\web\" >nul

if not exist "%DEST%\api\config.php" (
    copy /Y "%DEST%\api\config.example.php" "%DEST%\api\config.php" >nul
    echo [OK] Creato file locale %DEST%\api\config.php (da config.example.php).
) else (
    echo [INFO] %DEST%\api\config.php esiste gia' e non e' stato sovrascritto.
)

echo.
echo [COMPLETATO] File copiati con successo!
echo   1. Assicurati che Apache e MySQL siano verdi nel pannello XAMPP.
echo   2. Importa una sola volta db\smart_campus.sql in http://localhost/phpmyadmin
echo   3. Verifica API REST:  http://localhost/smart-campus/api/aule.php
echo   4. Apri Dashboard Web: http://localhost/smart-campus/web/index.html
echo.
pause
