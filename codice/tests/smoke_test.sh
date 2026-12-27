#!/usr/bin/env bash
# Smart Campus — Smoke Test REST API (Bash/Linux/macOS)
# Uso: ./smoke_test.sh [BASE_URL] [TOKEN]
set -euo pipefail

BASE_URL="${1:-http://localhost/smart-campus/api}"
TOKEN="${2:-SMART-CAMPUS-2026-DEMO}"

echo "=== 1. GET elenco aule (atteso 200) ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" "${BASE_URL}/aule.php"

echo "=== 2. GET aula inesistente (atteso 404) ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" "${BASE_URL}/aule.php?codice=NON-ESISTE"

echo "=== 3. POST lettura senza token (atteso 401) ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X POST "${BASE_URL}/letture.php" \
  -H "Content-Type: application/json" \
  -d '{"aula":"LAB-INFO-2","sensore":"CO2","valore":920}'

echo "=== 4. POST lettura con token valido (atteso 201) ==="
curl -s -w "\nHTTP %{http_code}\n" -X POST "${BASE_URL}/letture.php" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{"aula":"LAB-INFO-2","sensore":"CO2","valore":1280}'

echo "=== 5. PUT soglia fuori range (atteso 422) ==="
curl -s -o /dev/null -w "HTTP %{http_code}\n" -X PUT "${BASE_URL}/soglie.php" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ${TOKEN}" \
  -d '{"aula":"LAB-INFO-2","soglia_co2":50}'
