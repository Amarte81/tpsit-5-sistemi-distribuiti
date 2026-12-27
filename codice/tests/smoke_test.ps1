# Smart Campus — Smoke Test REST API per Windows PowerShell (Moduli T7 e T10)
# Uso: .\smoke_test.ps1 [-BaseUrl "http://localhost/smart-campus/api"] [-Token "SMART-CAMPUS-2026-DEMO"]

param(
    [string]$BaseUrl = "http://localhost/smart-campus/api",
    [string]$Token = "SMART-CAMPUS-2026-DEMO"
)

Write-Host "=== 1. GET elenco aule (atteso HTTP 200) ===" -ForegroundColor Cyan
curl.exe -s -o NUL -w "HTTP %{http_code}\n" "$BaseUrl/aule.php"

Write-Host "=== 2. GET aula inesistente (atteso HTTP 404) ===" -ForegroundColor Cyan
curl.exe -s -o NUL -w "HTTP %{http_code}\n" "$BaseUrl/aule.php?codice=NON-ESISTE"

Write-Host "=== 3. POST lettura senza token (atteso HTTP 401) ===" -ForegroundColor Cyan
curl.exe -s -o NUL -w "HTTP %{http_code}\n" -X POST "$BaseUrl/letture.php" `
  -H "Content-Type: application/json" `
  -d '{"aula":"LAB-INFO-2","sensore":"CO2","valore":920}'

Write-Host "=== 4. POST lettura con token valido (atteso HTTP 201) ===" -ForegroundColor Cyan
curl.exe -s -w "\nHTTP %{http_code}\n" -X POST "$BaseUrl/letture.php" `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer $Token" `
  -d '{"aula":"LAB-INFO-2","sensore":"CO2","valore":1280}'

Write-Host "=== 5. PUT aggiornamento soglia con valore fuori range (atteso HTTP 422) ===" -ForegroundColor Cyan
curl.exe -s -o NUL -w "HTTP %{http_code}\n" -X PUT "$BaseUrl/soglie.php" `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer $Token" `
  -d '{"aula":"LAB-INFO-2","soglia_co2":50}'
