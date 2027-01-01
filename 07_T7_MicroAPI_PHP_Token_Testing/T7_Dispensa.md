# T7 — Micro-API REST Stateless su XAMPP, Auth Token, CORS e Testing (curl)

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 3 · Web Services · **Durata:** 150 minuti  
> **Prerequisiti:** Modulo T5 (Git/branch), Modulo T6 (`API.md`) e basi PHP/PDO di Informatica 5ª  
> **Strumenti:** XAMPP (Apache + MySQL + PHP 8+), `curl`, Hoppscotch / Browser, VS Code  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

In Informatica 5ª hai usato PHP per generare pagine HTML protette da **sessioni e cookie**. Nelle architetture distribuite di **TPSIT**, però, un client desktop Java Swing o un server WebSocket non usa i cookie del browser: serve un **micro-servizio REST stateless** che risponde solo in **JSON**.

In questo modulo costruisci e testi su **XAMPP** le 3 micro-API di Smart Campus (`aule.php`, `letture.php`, `soglie.php`). Impari a gestire **CORS**, **autenticazione tramite Bearer Token / API Key** (con cenni a **JWT** e sicurezza OWASP API) e a testare ogni endpoint da terminale con **`curl`**.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — API protetta da sessione PHP, CORS wildcard cieco e test "a occhio" nel browser
```php
// PROBLEMA 1: session_start() rompe lo stateless (Java Swing non gestisce cookie di sessione!)
session_start();
// PROBLEMA 2: Access-Control-Allow-Origin: * espone l'API a qualsiasi sito esterno
header('Access-Control-Allow-Origin: *');
// PROBLEMA 3: token scritto in chiaro nel codice committato su GitHub!
if ($_GET['key'] !== '12345') die('no'); // Chiave nell'URL finisce nei log del server!
```

### DOPO — Micro-API stateless in `codice/api-php/common.php`
```php
// 1. Token letto da config.php (escluso da .gitignore) o variabile d'ambiente
$cfg = sc_config();
// 2. Verifica nell'header HTTP (mai nella query string!) con confronto constant-time
$authHeader = $_SERVER['HTTP_AUTHORIZATION'] ?? '';
$provided = stripos($authHeader, 'Bearer ') === 0 ? trim(substr($authHeader, 7)) : '';
if ($provided === '' || !hash_equals($cfg['api_token'], $provided)) {
    sc_json_response(401, ['errore' => 'Autenticazione richiesta o token non valido']);
}
```
- **Nessuna sessione:** funziona identicamente da `curl`, Java Swing, Dashboard Web e Server WebSocket.
- **Sicurezza reale:** token negli header HTTP, `hash_equals()` contro attacchi *timing*, CORS limitato all'origine ammessa e PDO Prepared Statements.

---

## 3. Concetti chiave e metodo operativo

### 3.1 Autenticazione Stateless: API Key, Bearer Token e cenni a JWT

| Meccanismo | Come viaggia in HTTP | Quando usarlo |
| :--- | :--- | :--- |
| **API Key (`X-API-Key`)** | `X-API-Key: SMART-CAMPUS-2026-DEMO` | Comunicazione semplice tra servizi (es. Server WS → API PHP). |
| **Bearer Token** | `Authorization: Bearer <token>` | Standard HTTP (RFC 6750) per API REST moderne. |
| **JWT (JSON Web Token)** | `Authorization: Bearer <header>.<payload>.<signature>` | Token **auto-contenuto e firmato**: il server verifica la firma crittografica senza interrogare il DB a ogni richiesta. |

> **Regola OWASP API Security:** non mettere mai token o password nell'URL (`?token=...`), perché gli URL vengono salvati in chiaro nella cronologia del browser e nei log di Apache/Nginx.

### 3.2 CORS e Preflight `OPTIONS` (ponte con Sistemi e Reti)
Per sicurezza (*Same-Origin Policy*), un browser che carica la Dashboard su `http://localhost:5500` blocca le chiamate `fetch` verso `http://localhost/smart-campus/api` se il server non invia gli header **CORS**:
- `Access-Control-Allow-Origin: http://localhost:5500` (origine controllata, non `*` cieco in produzione).
- `Access-Control-Allow-Methods: GET, POST, PUT, OPTIONS`.
- `Access-Control-Allow-Headers: Content-Type, Authorization, X-API-Key`.
- Quando il client invia `PUT` o l'header `Authorization`, il browser invia **prima** una richiesta automatica **`OPTIONS` (preflight)**: la nostra funzione `sc_setup_headers()` risponde `204 No Content` e autorizza la richiesta vera!

### 3.3 Testing professionale da terminale con `curl`
Testa sempre **sia i casi positivi (`200`, `201`) sia i casi negativi (`401`, `404`, `422`)**:
```bash
# 1. Lettura elenco aule (atteso 200 OK)
curl -i http://localhost/smart-campus/api/aule.php

# 2. Tentativo POST senza token (atteso 401 Unauthorized)
curl -i -X POST http://localhost/smart-campus/api/letture.php \
  -H "Content-Type: application/json" \
  -d '{"aula":"LAB-INFO-2","sensore":"CO2","valore":1250}'

# 3. Aggiornamento idempotente soglia con Bearer Token (atteso 200 OK)
curl -i -X PUT http://localhost/smart-campus/api/soglie.php \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer SMART-CAMPUS-2026-DEMO" \
  -d '{"aula":"LAB-INFO-2","soglia_co2":950}'
```

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Protezione dei rischi più diffusi nelle API:** *Broken Authentication* e *Broken Object Level Authorization* occupano le prime posizioni nella classifica **OWASP API Security Top 10** ([OWASP API Security Top 10 (2023)](https://owasp.org/API-Security/editions/2023/en/0x11-t10/)).
- **Standard CORS e JWT:** MDN documenta il meccanismo esatto del preflight `OPTIONS`, mentre RFC 7519 standardizza la struttura a 3 parti firmata dei JSON Web Token ([MDN — Cross-Origin Resource Sharing (CORS)](https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CORS) · [IETF RFC 7519 — JSON Web Token (JWT)](https://datatracker.ietf.org/doc/html/rfc7519)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **simulatore REST** e il **generatore parametrico** nelle slide LIM (`T7_LIM.html`).

### Livello Base
- **Traccia:** invii una richiesta `POST /api/letture.php` con un JSON valido ma dimentichi l'header `Authorization: Bearer ...`. Quale status HTTP restituisce `sc_require_token()`?
- **Indizio:** manca l'autenticazione del client.
- **Soluzione passo-passo:**
  1. `sc_require_token()` trova `$provided === ''`.
  2. Risponde immediatamente con **`401 Unauthorized`** e body JSON esplicativo.

### Livello Intermedio
- **Traccia:** invii `PUT /api/soglie.php` con token valido e body `{"aula":"LAB-INFO-2","soglia_co2":150}`. Il valore `150` è sotto il minimo consentito (`400..5000`). Quale codice HTTP restituisce `soglie.php`?
- **Indizio:** il JSON è sintatticamente valido (quindi non è `400`), ma i dati violano la regola di dominio.
- **Soluzione passo-passo:**
  1. `json_decode` riesce, ma `filter_var(..., ['min_range' => 400, 'max_range' => 5000])` restituisce `false`.
  2. L'endpoint risponde **`422 Unprocessable Entity`** con il messaggio sull'intervallo ammesso.

### Livello Avanzato
- **Traccia:** la tua Dashboard Web gira su `http://localhost:5500` ed esegue `fetch('http://localhost/smart-campus/api/soglie.php', { method: 'PUT', headers: { Authorization: 'Bearer ...' } })`. Prima del `PUT`, nella scheda Network del browser compare una richiesta `OPTIONS`. Perché il browser la invia e cosa succede se PHP non la gestisce?
- **Indizio:** pensa al meccanismo CORS preflight per metodi diversi da `GET`/`HEAD` o header personalizzati.
- **Soluzione passo-passo:**
  1. Poiché la richiesta è cross-origin, usa `PUT` e invia `Authorization`, il browser effettua un **preflight `OPTIONS`** per chiedere il permesso al server.
  2. Se PHP non rispondesse `204 No Content` con `Access-Control-Allow-Methods` e `Access-Control-Allow-Headers` (e invece restituisse `405` o `401`), il browser **bloccherebbe la `PUT`** senza nemmeno inviarla.

---

## 5. Laboratorio d'aula a 3 livelli (75 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Avvia XAMPP, importa `codice/db/smart_campus.sql`, lancia `codice/installa_su_xampp.bat` (che copia `api-php/` e `client-web/` in `C:\xampp\htdocs\smart-campus\` e crea `config.php` senza sovrascriverlo), consulta `codice/API.md` ed esegui `codice/tests/smoke_test.ps1` verificando i 5 codici (`200`, `404`, `401`, `201`, `422`). |
| **Intermedio** | Apri un branch Git `feat/api-filtri` e aggiungi a `GET /api/letture.php` un parametro opzionale `?solo_allarmi=1` che filtra con PDO solo le righe con `in_allarme = 1`. Testa con `curl`. |
| **Avanzato** | Estendi `GET /api/letture.php` con paginazione (`?page=1&limit=10`) restituendo un oggetto JSON con metadati `page`, `limit`, `total_records` e `letture`, poi verifica con Hoppscotch/curl e apri una Pull Request. |

---

## 6. Checklist di verifica finale (T7)

- [ ] Ho configurato `smart_campus.sql` e le 3 micro-API PHP su XAMPP senza committare `config.php`.
- [ ] Proteggo gli endpoint di scrittura (`POST`/`PUT`) con `Authorization: Bearer` / `X-API-Key` e `hash_equals()`.
- [ ] So spiegare cos'è il preflight CORS `OPTIONS` e come configurare gli header `Access-Control-*`.
- [ ] Eseguo test ripetibili con `curl` verificando sia i successi (`200`/`201`) sia gli errori (`400`/`401`/`404`/`422`).

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **API Key (`X-API-Key`)** | Chiave segreta inviata in un header HTTP per autenticare comunicazioni tra servizi o client autorizzati. |
| **Bearer Token** | Token di accesso trasmesso nell'header standard `Authorization: Bearer <token>` (RFC 6750). |
| **CORS** | Meccanismo di header HTTP (`Access-Control-Allow-*`) con cui un server autorizza richieste da un'origine diversa. |
| **`curl`** | Strumento da riga di comando per inviare richieste HTTP (`GET`, `POST`, `PUT`) e ispezionare header e status code. |
| **`hash_equals()`** | Funzione PHP di confronto a tempo costante che impedisce attacchi *timing* durante la verifica dei token. |
| **JWT (JSON Web Token)** | Token compatto e firmato (`Header.Payload.Signature`) che trasporta identità e scadenza senza query al DB. |
| **OWASP API Top 10** | Classifica internazionale dei rischi di sicurezza più critici nelle API REST (es. Broken Authentication). |
| **PDO Prepared Statement** | Query SQL compilata separando il comando dai parametri (`:codice`) per neutralizzare la SQL Injection. |
| **Preflight `OPTIONS`** | Richiesta automatica inviata dal browser prima di `PUT` o header personalizzati per verificare i permessi CORS. |
| **Same-Origin Policy** | Regola di sicurezza del browser che blocca richieste JavaScript verso protocolli, domini o porte diversi. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[OWASP — API Security Top 10 (2023)](https://owasp.org/API-Security/editions/2023/en/0x11-t10/)** | Primaria | Classifica industriale dei rischi specifici delle API REST (Broken Auth, input, rate limit). | Traduce principi teorici di sicurezza in controlli verificabili su PHP. | Fondazione no-profit autorevole a livello mondiale. | **Grado A** |
| **[MDN Web Docs — Cross-Origin Resource Sharing (CORS)](https://developer.mozilla.org/en-US/docs/Web/HTTP/Guides/CORS)** | Primaria | Spiegazione tecnica esatta di Same-Origin Policy e preflight `OPTIONS`. | Permette di risolvere gli errori CORS reali in laboratorio XAMPP/VS Code. | Documentazione aperta della comunità Web. | **Grado A** |
| **[IETF RFC 7519 — JSON Web Token (JWT)](https://datatracker.ietf.org/doc/html/rfc7519)** | Primaria | Standard ufficiale del formato firmato `Header.Payload.Signature`. | Fondamentale per l'autenticazione stateless moderna in azienda. | Standard aperto IETF. | **Grado A** |
| **[PHP Manual — hash_equals & PDO Prepared Statements](https://www.php.net/manual/en/function.hash-equals.php)** | Primaria | Documentazione ufficiale PHP 8+ per confronti constant-time e query sicure. | Codice direttamente usato in `codice/api-php/common.php`. | Fonte primaria ufficiale PHP Group. | **Grado A** |
| **[Manuale Tecnico di Informatica — Riferimenti 2026 (Sez. Sicurezza & REST)](https://github.com/Amarte81/informatica-5-manuale-maturita-2026)** | Secondaria | Raccordo diretto tra sicurezza web PHP 8+ di Informatica e micro-API REST di TPSIT. | Esempi pronti per XAMPP e Seconda Prova. | Triangolato con PHP Manual e OWASP API Top 10. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T7*
