# Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps

**Disciplina:** TPSIT · **Destinatari:** Classe 5ª ITIS Informatica  
**Autore:** Prof. Marco R. Cristaldi  
**Strumenti di realizzazione:** Materiali progettati e realizzati con il supporto dell'intelligenza artificiale **Google Gemini**.  
**Sito navigabile (GitHub Pages):** https://Amarte81.github.io/tpsit-5-sistemi-distribuiti/  
**Architettura del progetto:** [`STRUTTURA_PROGETTO.md`](STRUTTURA_PROGETTO.md)

Percorso integrativo TPSIT 5ª bilanciato 50/50 tra Esame di Stato e mondo del lavoro: WebSocket in Java puro, interoperabilità PHP/Java Swing/Web, Git & GitHub workflow, uso critico dell'IA, Docker e CI/CD.

## Standard Didattico e Visivo

- **`assets/course-common.css` e `assets/course-common.js`**: stile e interazioni condivise da tutte le pagine (tema **Chiaro** di default per LIM + toggle **Scuro**, zoom testo `A−`/`A+`, scroll continuo su smartphone 9:16 con header a scomparsa, navigazione tra nodi).
- **`<ID>_Dispensa.md`**: dispensa discorsiva **Easy-to-Read** per studio e stampa A4 (frasi brevi, forma attiva, parole chiave in grassetto, esempi guidati, laboratorio a 3 livelli, box evidenze e **Tabella Fonti KSM unica 35/40/25** con categorie Primaria/Secondaria, senza Grado D).
- **`<ID>_LIM.html`**: slide navigabili widescreen **estratte dalla dispensa** (font **Lexend** + **JetBrains Mono**, layout **a 2 colonne 50/50** nelle slide di contenuto con colonna singola solo per grafici, widget e codice, zero bibliografia, generatori parametrici di esercizi `Base / Intermedio / Avanzato`, vista completa/stampa).

## Indice dei Moduli (30 ore · 5 UDA)

| Modulo | UDA / Titolo | Durata | Slide LIM (`.html`) | Dispensa Stampa (`.md`) | Stato |
| :--- | :--- | :-: | :--- | :--- | :--- |
| `T1` | Dai Socket TCP ai WebSocket: Handshake RFC 6455 | 120 min | [`T1_LIM.html`](01_T1_Da_Socket_a_WebSocket/T1_LIM.html) | [`T1_Dispensa.md`](01_T1_Da_Socket_a_WebSocket/T1_Dispensa.md) | Pronto |
| `T2` | Server WebSocket Concorrente in Java con Gson e Messaggi JSON+MD | 120 min | [`T2_LIM.html`](02_T2_Server_WebSocket_Java_JSON/T2_LIM.html) | [`T2_Dispensa.md`](02_T2_Server_WebSocket_Java_JSON/T2_Dispensa.md) | Pronto |
| `T3` | Interoperabilità Live: Client Desktop Java Swing (EDT) e Dashboard Web | 180 min | [`T3_LIM.html`](03_T3_Client_Eterogenei_Swing_Web/T3_LIM.html) | [`T3_Dispensa.md`](03_T3_Client_Eterogenei_Swing_Web/T3_Dispensa.md) | Pronto |
| `T4` | Polling, SSE, WebSocket e MQTT: Scegliere il Protocollo Real-Time | 60 min | [`T4_LIM.html`](04_T4_Architetture_RealTime_MQTT/T4_LIM.html) | [`T4_Dispensa.md`](04_T4_Architetture_RealTime_MQTT/T4_Dispensa.md) | Pronto |
| `T5` | Git & GitHub Workflow: `.gitignore`, Branch, Pull Request e Conflitti | 180 min | [`T5_LIM.html`](05_T5_Git_GitHub_Workflow/T5_LIM.html) | [`T5_Dispensa.md`](05_T5_Git_GitHub_Workflow/T5_Dispensa.md) | Pronto |
| `T6` | Architetture Distribuite, Web Services REST/JSON e Confronto SOAP/XML | 120 min | [`T6_LIM.html`](06_T6_Architetture_Distribuite_REST_SOAP/T6_LIM.html) | [`T6_Dispensa.md`](06_T6_Architetture_Distribuite_REST_SOAP/T6_Dispensa.md) | Pronto |
| `T7` | Micro-API REST Stateless su XAMPP, Auth Token, CORS e Testing (`curl`) | 150 min | [`T7_LIM.html`](07_T7_MicroAPI_PHP_Token_Testing/T7_LIM.html) | [`T7_Dispensa.md`](07_T7_MicroAPI_PHP_Token_Testing/T7_Dispensa.md) | Pronto |
| `T8` | Client Java Swing con `HttpClient` e Integrazione Ibrida REST + WebSocket | 150 min | [`T8_LIM.html`](08_T8_Client_Swing_HttpClient_Ibrido/T8_LIM.html) | [`T8_Dispensa.md`](08_T8_Client_Swing_HttpClient_Ibrido/T8_Dispensa.md) | Pronto |
| `T9` | Palestra e Verifica Pratica Intermedia: Modulo Smart Campus | 120 min | [`T9_LIM.html`](09_T9_Verifica_Intermedia_SmartCampus/T9_LIM.html) | [`T9_Dispensa.md`](09_T9_Verifica_Intermedia_SmartCampus/T9_Dispensa.md) | Pronto |
| `T10` | Uso Critico dell'IA nel Coding: Caccia alle Allucinazioni, Test e Sicurezza | 180 min | [`T10_LIM.html`](10_T10_IA_Consapevole_CodeReview/T10_LIM.html) | [`T10_Dispensa.md`](10_T10_IA_Consapevole_CodeReview/T10_Dispensa.md) | Pronto |
| `T11` | Container (Docker/Compose), CI/CD GitHub Actions e Cloud in Produzione | 180 min | [`T11_LIM.html`](11_T11_Docker_CICD_Cloud_Concettuale/T11_LIM.html) | [`T11_Dispensa.md`](11_T11_Docker_CICD_Cloud_Concettuale/T11_Dispensa.md) | Pronto |
| `T12` | Difesa Orale Smart Campus, Capolavoro e Tracce Esame di Stato | 120 min | [`T12_LIM.html`](12_T12_Difesa_Progetto_Colloquio_Esame/T12_LIM.html) | [`T12_Dispensa.md`](12_T12_Difesa_Progetto_Colloquio_Esame/T12_Dispensa.md) | Pronto |
| `T13` | Palestra e Verifica Finale Completa: Sistemi Distribuiti (stile Esame) | 120 min | [`T13_LIM.html`](13_T13_Verifica_Finale_Sistemi_Distribuiti/T13_LIM.html) | [`T13_Dispensa.md`](13_T13_Verifica_Finale_Sistemi_Distribuiti/T13_Dispensa.md) | Pronto |

## Progetto Filo Rosso: *Smart Campus* (`codice/`)

Tutto il codice di riferimento compilabile e testato è in [`codice/`](codice/README.md) (contratto completo in [`codice/API.md`](codice/API.md)):
- **Server WebSocket in Java puro (`codice/ws-java/`):** `MiniWebSocketServer.java` su `ServerSocket` (zero JAR WebSocket) + solo `gson-2.11.0.jar`, `SmartCampusWsServer.java` (con sincronizzazione soglie all'avvio da REST API), `SensoreSimulatore.java` e script `.bat` per Windows.
- **Client Desktop Java Swing (`codice/client-swing/`):** `SmartCampusSwingClient.java` (JDK 11+ `HttpClient` + `WebSocket` nativi, thread-safe sull'EDT).
- **Dashboard Web (`codice/client-web/`):** interfaccia HTML5/CSS3/JS (`fetch` + `WebSocket`, DOM XSS-safe) con **Modalità Demo Offline 1-click** (`?demo=1`) pronta per la LIM su GitHub Pages senza server locali.
- **Micro-API REST PHP 8+ (`codice/api-php/` + `codice/db/smart_campus.sql`):** `aule.php`, `letture.php`, `soglie.php` stateless per XAMPP con Bearer Token / `X-API-Key`, CORS, PDO e installer rapido Windows [`codice/installa_su_xampp.bat`](codice/installa_su_xampp.bat).
- **Audit IA, Palestra T9, Docker & CI:** `codice/ai-audit-sfida/`, `codice/verifica-t9-palestra/`, `codice/docker/`, `codice/tests/` e workflow automatico [`.github/workflows/ci.yml`](.github/workflows/ci.yml) (audit KSM/LIM + Java WS E2E + test funzionali HTTP REST PHP).


