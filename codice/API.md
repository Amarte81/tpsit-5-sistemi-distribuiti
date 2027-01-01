# Specifica Contratto API REST & WebSocket — *Smart Campus* (`API.md`)

**Versione:** `1.0` · **Formato:** `application/json; charset=utf-8`  
**Base URL REST (XAMPP):** `http://localhost/smart-campus/api`  
**Base URL REST (Docker):** `http://localhost:8080/api`  
**Endpoint WebSocket Live:** `ws://localhost:8081`

---

## 1. Autenticazione e Intestazioni Comuni

- Le rotte di **lettura (`GET`)** sono pubbliche per dashboard e monitor interni.
- Le rotte di **modifica (`POST`, `PUT`)** sono **stateless** e richiedono obbligatoriamente **uno** dei seguenti header HTTP:
  - `Authorization: Bearer <API_TOKEN>` *(raccomandato, RFC 6750)*
  - `X-API-Key: <API_TOKEN>`
- Token didattico predefinito (`config.example.php`): `SMART-CAMPUS-2026-DEMO` (in produzione va sostituito in `config.php` / `.env`, mai committato su Git).
- Tutte le rotte supportano il **preflight CORS `OPTIONS`** rispondendo **`204 No Content`**.

---

## 2. Riepilogo Endpoint REST

| Metodo | Endpoint | Idempotente | Auth | Descrizione | Codici di Stato |
| :---: | :--- | :---: | :---: | :--- | :--- |
| `GET` | `/aule.php` | Sì | No | Elenco completo delle aule con soglie e stato corrente | `200`, `500` |
| `GET` | `/aule.php?codice={COD}` | Sì | No | Dettaglio di una singola aula (es. `LAB-INFO-2`) | `200`, `404`, `500` |
| `GET` | `/letture.php[?aula={COD}&limit={N}]` | Sì | No | Ultimi `N` eventi/letture (`1..100`, default `25`) | `200`, `500` |
| `POST` | `/letture.php` | **No** | **Sì** | Registra una nuova rilevazione o allarme e aggiorna lo stato aula | `201`, `400`, `401`, `404`, `422`, `500` |
| `PUT` | `/soglie.php` | **Sì** | **Sì** | Aggiorna `soglia_co2` (`400..5000`) e/o `soglia_temp` (`15..45`) | `200`, `400`, `401`, `404`, `422`, `500` |

---

## 3. Dettaglio Payload ed Esempi

### 3.1 `GET /aule.php?codice=LAB-INFO-2`
**Risposta `200 OK`:**
```json
{
  "aula": {
    "codice": "LAB-INFO-2",
    "nome": "Laboratorio Informatica 2",
    "piano": 1,
    "soglia_co2": 1000,
    "soglia_temp": 26.5,
    "stato": "OK",
    "aggiornato_il": "2026-04-14 10:12:00"
  }
}
```
**Risposta `404 Not Found`:**
```json
{
  "errore": "Aula non trovata",
  "codice": "LAB-999"
}
```

### 3.2 `POST /letture.php`
**Richiesta:**
```http
POST /smart-campus/api/letture.php HTTP/1.1
Content-Type: application/json
Authorization: Bearer SMART-CAMPUS-2026-DEMO

{
  "aula": "LAB-INFO-2",
  "sensore": "CO2",
  "valore": 1350,
  "unita": "ppm"
}
```
**Risposta `201 Created`:**
```json
{
  "messaggio": "Lettura salvata correttamente",
  "id": 4,
  "aula": "LAB-INFO-2",
  "sensore": "CO2",
  "valore": 1350,
  "soglia": 1000,
  "in_allarme": true,
  "report_md": "### Allarme CO2 — **LAB-INFO-2**\n- Valore rilevato: `1350 ppm` (soglia `1000 ppm`)"
}
```

### 3.3 `PUT /soglie.php` (Idempotente)
**Richiesta:**
```json
{
  "aula": "LAB-INFO-2",
  "soglia_co2": 950
}
```
**Risposta `200 OK`:**
```json
{
  "messaggio": "Soglie aggiornate correttamente",
  "aula": "LAB-INFO-2",
  "soglia_co2": 950,
  "soglia_temp": 26.5
}
```
**Risposta `422 Unprocessable Entity` (valore fuori dominio):**
```json
{
  "errore": "soglia_co2 deve essere un intero compreso tra 400 e 5000 ppm"
}
```

---

## 4. Contratto Messaggi WebSocket (`ws://localhost:8081`)

| Direzione | `tipo` | Campi principali | Effetto |
| :--- | :--- | :--- | :--- |
| Client → Server | `ISCRIVI` | `aula` (`"ALL"` o codice aula) | Filtra gli eventi ricevuti da quella connessione |
| Sensore → Server | `TELEMETRIA` | `aula`, `sensore` (`CO2\|TEMP\|RUMORE`), `valore`, `unita` | Valuta la soglia ed emette `TELEMETRIA` o `ALLARME_SOGLIA` |
| Client → Server | `AGGIORNA_SOGLIA` | `aula`, `soglia` (`400..5000`) | Allinea subito in RAM la soglia CO2 del server WebSocket |
| Server → Client | `ALLARME_SOGLIA` | `aula`, `sensore`, `valore`, `soglia`, `timestamp`, `report_md` | Notifica push real-time + salvataggio asincrono su REST PHP |
| Server → Client | `INFO` / `ERRORE` | `timestamp`, `report_md` | Messaggio di benvenuto o diagnostica errore |
