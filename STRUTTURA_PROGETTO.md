# Struttura del Progetto — Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps

Questo file è la **mappa architetturale ufficiale** del corso. Ogni modifica a cartelle, nodi, prerequisiti o stato di avanzamento va aggiornata qui prima di rigenerare `README.md` e `index.html`.

## 1. Configurazione del Corso

```yaml
course_code: "TPSIT-5-SD"
course_title: "Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps"
course_subtitle: "Classe 5ª ITIS Informatica · Dai Socket Java alla piattaforma interoperabile Smart Campus (30 ore · 13 moduli)"
discipline: "TPSIT" # es. Informatica / TPSIT / Sistemi e Reti / Matematica / Fisica
target_audience: "Classe 5ª ITIS Informatica" # es. Classi 4ª–5ª ITIS Informatica / Docenti STEM
total_duration_hours: 30.0
github_owner: "Amarte81"
github_repo: "tpsit-5-sistemi-distribuiti"
github_pages_url: "https://Amarte81.github.io/tpsit-5-sistemi-distribuiti/"
author: "Prof. Marco R. Cristaldi"
ai_credits: "Google Gemini"
enable_classroom_voting: false # true solo per corsi con bivi votabili in aula
drive_root_id: "1lIqYOvHcoEoF50MLmDr1u5VEBpPJ3m05" # opzionale: compila solo se il corso sincronizza anche con Google Drive
```

## 2. Palette Cromatica per Ruolo del Nodo (gestita da `assets/course-common.css`)

Ogni pagina imposta `data-node-type="<ruolo>"` su `<body>`; il foglio di stile comune applica automaticamente l'accento sia in **Tema Chiaro** (default LIM) sia in **Tema Scuro** (`[data-theme="dark"]`):

| Ruolo (`type`) | Etichetta | Accento Light | Accento Dark |
| :--- | :--- | :--- | :--- |
| `mandatory` | Obbligatorio | `#047857` (Emerald) | `#10b981` |
| `core` | Spina Dorsale | `#0369a1` (Sky) | `#38bdf8` |
| `bivio` | Bivio d'Aula | `#b45309` (Amber) | `#f59e0b` |
| `leaf` | Approfondimento | `#475569` (Slate) | `#94a3b8` |
| `advanced` | Avanzato / Extra | `#7e22ce` (Purple) | `#c084fc` |

## 3. Convenzioni di Cartelle e File

- **Asset condivisi (`assets/`):** `assets/course-common.css` e `assets/course-common.js` governano tema Chiaro/Scuro, zoom `A−`/`A+`, header sticky, scroll continuo mobile 9:16, navigazione slide e widget in tutte le pagine.
- **Cartelle radice numerate (`01_<ID>_<Slug>/`):** rappresentano i moduli principali in ordine di svolgimento.
- **Sottocartelle annidate (`<CartellaPadre>/<SubID>_<Slug>/`):** rappresentano sotto-argomenti, bivi o foglie di approfondimento.
- **Coppia obbligatoria per ogni nodo:**
  1. `<ID>_Dispensa.md` — **unica fonte di verità**: testo discorsivo Easy-to-Read, esempi, laboratorio a 3 livelli, checklist e **Tabella Fonti KSM unica** (`35/40/25`, colonna `Categoria` Primaria/Secondaria, almeno 1 fonte primaria, escluso Grado D).
  2. `<ID>_LIM.html` — **estratto dalla dispensa**: slide navigabili in `Lexend` + `JetBrains Mono` collegate a `assets/course-common.css` e `assets/course-common.js`, **sempre a 2 colonne 50/50** sulle slide di contenuto (eccezioni: `.single-col-wide` per slide `chart` / `widget` / `code`; `.single-col-narrow` max `65ch` per copertina e checklist), zero bibliografia, generatore parametrico di esercizi `Base / Intermedio / Avanzato` nei nodi con `has_generator: true`.

## 4. Albero delle Cartelle del Repository

```text
tpsit-5-sistemi-distribuiti/
├── .github/
│   └── workflows/
│       └── ci.yml
├── .gitignore
├── .nojekyll
├── assets/
│   ├── course-common.css
│   └── course-common.js
├── codice/
│   ├── README.md
│   ├── API.md
│   ├── installa_su_xampp.bat
│   ├── db/smart_campus.sql
│   ├── api-php/ (config.example.php, common.php, aule.php, letture.php, soglie.php)
│   ├── ws-java/ (HandshakeDemoServer.java, MiniWebSocketServer.java, SmartCampusWsServer.java, SensoreSimulatore.java, lib/gson-2.11.0.jar, *.bat)
│   ├── client-swing/ (SmartCampusSwingClient.java, avvia_client_swing.bat)
│   ├── client-web/ (index.html, app.js, styles.css)
│   ├── ai-audit-sfida/ (README.md, endpoint_audit_buggy.php, ModuloAuditBuggy.java, AI_REVIEW_LOG.template.md)
│   ├── verifica-t9-palestra/ (README.md, palestra_aule_starter.php, PalestraSwingStarter.java)
│   ├── docker/ (Dockerfile.ws-java, Dockerfile.api-php, docker-compose.yml, .env.example, README.md)
│   └── tests/ (sample_telemetria.json, smoke_test.ps1, smoke_test.sh, WsEndToEndTest.java, ci_validate_and_rest_test.py)
├── index.html
├── README.md
├── STRUTTURA_PROGETTO.md
├── 01_T1_Da_Socket_a_WebSocket/
│   ├── T1_Dispensa.md
│   └── T1_LIM.html
├── 02_T2_Server_WebSocket_Java_JSON/
│   ├── T2_Dispensa.md
│   └── T2_LIM.html
├── 03_T3_Client_Eterogenei_Swing_Web/
│   ├── T3_Dispensa.md
│   └── T3_LIM.html
├── 04_T4_Architetture_RealTime_MQTT/
│   ├── T4_Dispensa.md
│   └── T4_LIM.html
├── 05_T5_Git_GitHub_Workflow/
│   ├── T5_Dispensa.md
│   └── T5_LIM.html
├── 06_T6_Architetture_Distribuite_REST_SOAP/
│   ├── T6_Dispensa.md
│   └── T6_LIM.html
├── 07_T7_MicroAPI_PHP_Token_Testing/
│   ├── T7_Dispensa.md
│   └── T7_LIM.html
├── 08_T8_Client_Swing_HttpClient_Ibrido/
│   ├── T8_Dispensa.md
│   └── T8_LIM.html
├── 09_T9_Verifica_Intermedia_SmartCampus/
│   ├── T9_Dispensa.md
│   └── T9_LIM.html
├── 10_T10_IA_Consapevole_CodeReview/
│   ├── T10_Dispensa.md
│   └── T10_LIM.html
├── 11_T11_Docker_CICD_Cloud_Concettuale/
│   ├── T11_Dispensa.md
│   └── T11_LIM.html
├── 12_T12_Difesa_Progetto_Colloquio_Esame/
│   ├── T12_Dispensa.md
│   └── T12_LIM.html
├── 13_T13_Verifica_Finale_Sistemi_Distribuiti/
│   ├── T13_Dispensa.md
│   └── T13_LIM.html
```

## 5. Mappa dei Nodi, Prerequisiti e Stato

| ID | Padre | Percorso Cartella | Titolo del Modulo | Ruolo (`type`) | Durata (min) | Prerequisiti | Generatore Esercizi | Stato | Drive Folder ID (opz.) |
| :--- | :--- | :--- | :--- | :--- | :-: | :--- | :-: | :--- | :--- |
| `T1` | — | `01_T1_Da_Socket_a_WebSocket` | Dai Socket TCP ai WebSocket: Handshake RFC 6455 | `mandatory` | 120 | `Socket` | Sì | Pronto | `1_kJ8G9_pfz1P2HfgzLRiw9yBjuklOtBN` |
| `T2` | — | `02_T2_Server_WebSocket_Java_JSON` | Server WebSocket Concorrente in Java con Gson e Messaggi JSON+MD | `core` | 120 | `T1` | Sì | Pronto | `1ez3Pl_bHR-QnWhcxuUXW5ABMkykgLHZE` |
| `T3` | — | `03_T3_Client_Eterogenei_Swing_Web` | Interoperabilità Live: Client Desktop Java Swing (EDT) e Dashboard Web | `core` | 180 | `T2` | Sì | Pronto | `1TmyjXXk3zjh8uDtzhTAb2ERehIn7mtWy` |
| `T4` | — | `04_T4_Architetture_RealTime_MQTT` | Polling, SSE, WebSocket e MQTT: Scegliere il Protocollo Real-Time | `core` | 60 | `T3` | Sì | Pronto | `1wlYjykjsz0r5dd9x0VwbcwpNtbo7KkWm` |
| `T5` | — | `05_T5_Git_GitHub_Workflow` | Git & GitHub Workflow: .gitignore, Branch, Pull Request e Conflitti | `mandatory` | 180 | `T3` | No | Pronto | `1e9SmUZXHarFvJ8kHc_soMSLbSC_cPX01` |
| `T6` | — | `06_T6_Architetture_Distribuite_REST_SOAP` | Architetture Distribuite, Web Services REST/JSON e Confronto SOAP/XML | `core` | 120 | `T4` | Sì | Pronto | `199oVGcytQWi987BCDClAgA7dBMl8UWVT` |
| `T7` | — | `07_T7_MicroAPI_PHP_Token_Testing` | Micro-API REST Stateless su XAMPP, Auth Token, CORS e Testing (curl) | `core` | 150 | `T5`, `T6` | Sì | Pronto | `143I6dQRMBQHDO5vPx8sAOtwj6zbQ9X5a` |
| `T8` | — | `08_T8_Client_Swing_HttpClient_Ibrido` | Client Java Swing con HttpClient e Integrazione Ibrida REST + WebSocket | `core` | 150 | `T3`, `T7` | Sì | Pronto | `1_ZBseSAAYscJXs3SyNveIBT649OQmvbR` |
| `T9` | — | `09_T9_Verifica_Intermedia_SmartCampus` | Palestra e Verifica Pratica Intermedia: Modulo Smart Campus | `mandatory` | 120 | `T7`, `T8` | No | Pronto | `1NTnDHZvVkMAUHV6R8V3zWGkhdJslSGuv` |
| `T10` | — | `10_T10_IA_Consapevole_CodeReview` | Uso Critico dell'IA nel Coding: Caccia alle Allucinazioni, Test e Sicurezza | `core` | 180 | `T5`, `T8` | Sì | Pronto | `1dEiP9k79Zh-9w8csgmYxSUx5YdPKMLXN` |
| `T11` | — | `11_T11_Docker_CICD_Cloud_Concettuale` | Container (Docker/Compose), CI/CD GitHub Actions e Cloud in Produzione | `advanced` | 180 | `T5`, `T8` | Sì | Pronto | `101zp2ZrPNToekAGc73dmSauumFBA7JJl` |
| `T12` | — | `12_T12_Difesa_Progetto_Colloquio_Esame` | Difesa Orale Smart Campus, Capolavoro e Tracce Esame di Stato | `advanced` | 120 | `T9`, `T10`, `T11` | No | Pronto | `1D99Q3lmNASQfLW-FX0pL8dRDwHihR5Ds` |
| `T13` | — | `13_T13_Verifica_Finale_Sistemi_Distribuiti` | Palestra e Verifica Finale Completa: Sistemi Distribuiti (stile Esame) | `mandatory` | 120 | `T9`, `T10`, `T11`, `T12` | No | Pronto | `1QSg7NEEhIF8Hk6n8sSVtFbtPrGQn1wy8` |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini*
