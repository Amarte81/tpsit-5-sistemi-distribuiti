# T6 — Architetture Distribuite, Web Services REST/JSON e Confronto SOAP/XML

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 3 · Web Services · **Durata:** 120 minuti  
> **Prerequisiti:** Modulo T4 (distinzione tra canali real-time e risorse persistenti)  
> **Strumenti:** LIM, VS Code (redazione specifica `API.md`)  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Nel modulo T4 hai visto che i WebSocket sono perfetti per gli allarmi live, ma non bastano per consultare lo storico di un mese o configurare le soglie su database. Per gestire **risorse persistenti** in modo interoperabile tra sistemi diversi, il software moderno usa i **Web Services REST** basati su **HTTP e JSON**.

Questo argomento è il **cuore teorico-pratico di TPSIT 5ª** all'Esame di Stato (Seconda Prova e Colloquio) e costituisce lo standard nel 90% delle aziende software. Imparerai a progettare URI REST puliti, scegliere verbi e codici HTTP corretti (incluso il concetto di **idempotenza**) e confrontare **REST+JSON** con **SOAP+XML**.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — URL stile "azione RPC" e status HTTP sempre `200 OK`
```http
GET  /api/getAllAule.php
POST /api/cancellaLettura.php?id=42
# Anche se l'id 42 non esiste, risponde HTTP 200 OK con {"ok": false, "msg": "errore"}
```
- Mescola verbi dentro gli URL (`getAllAule`, `cancellaLettura`) ignorando la semantica di HTTP.
- Usare `GET` o `POST` per tutto impedisce ai client e ai proxy di sapere se una richiesta è sicura da ripetere.

### DOPO — Design REST orientato alle risorse e codici HTTP semantici
```http
GET    /api/aule.php?codice=LAB-INFO-2   -> 200 OK (oppure 404 Not Found)
POST   /api/letture.php                  -> 201 Created (oppure 401 / 422)
PUT    /api/soglie.php                   -> 200 OK (aggiornamento idempotente)
```
- Gli **URI identificano risorse (sostantivi)**, i **verbi HTTP esprimono l'azione**, gli **status code comunicano l'esito** in modo standardizzato.

---

## 3. Concetti chiave e metodo operativo

### 3.1 Evoluzione delle architetture distribuite (ottica Esame)
1. **2-Tier (Client-Server):** il client parla direttamente con il database (poco sicuro e difficile da aggiornare).
2. **3-Tier (Presentazione · Logica · Dati):** client leggero (Browser o Swing) ↔ Server applicativo (API PHP / WS Java) ↔ Database (MySQL). È l'architettura di **Smart Campus**.
3. **SOA (Service-Oriented Architecture) e Microservizi:** l'applicazione è suddivisa in servizi indipendenti che comunicano in rete tramite API standard (es. servizio `api-php` per lo storico + servizio `ws-java` per il real-time).

### 3.2 I 4 pilastri di REST (Representational State Transfer)
- **Stateless (senza stato lato server):** ogni richiesta HTTP contiene tutte le informazioni per essere capita (incluso il token di autenticazione). Il server **non** usa sessioni PHP legate ai cookie.
- **Risorse e URI:** nomi chiari al plurale (`/api/aule`, `/api/letture`).
- **Interfaccia uniforme (Verbi HTTP e Idempotenza):**

| Verbo HTTP | Operazione | Idempotente? | Significato pratico | Codici tipici |
| :--- | :--- | :---: | :--- | :--- |
| **`GET`** | Legge una risorsa | **Sì** (e sicuro) | Ripeterlo 10 volte non modifica il DB. | `200`, `404` |
| **`POST`** | Crea una nuova risorsa | **No** | Ripeterlo 2 volte inserisce 2 righe nel DB! | `201`, `400`, `401`, `422` |
| **`PUT`** | Aggiorna/sostituisce stato | **Sì** | Impostare `soglia_co2 = 950` 1 o 5 volte dà lo stesso risultato finale. | `200`, `401`, `404`, `422` |
| **`DELETE`** | Rimuove una risorsa | **Sì** | Dopo la prima cancellazione la risorsa resta eliminata. | `200`, `204`, `404` |

- **Famiglie di codici HTTP essenziali:** `2xx` successo (`200 OK`, `201 Created`, `204 No Content`), `4xx` errore client (`400 Bad Request`, `401 Unauthorized`, `403 Forbidden`, `404 Not Found`, `405 Method Not Allowed`, `409 Conflict`, `422 Unprocessable Entity`), `5xx` errore server (`500 Internal Server Error`).

### 3.3 Confronto d'Esame: REST + JSON vs SOAP + XML

| Criterio | REST + JSON | SOAP + XML |
| :--- | :--- | :--- |
| **Natura** | Stile architetturale leggero sopra HTTP | Protocollo rigoroso con busta XML (`Envelope`, `Header`, `Body`) |
| **Contratto** | Leggero (OpenAPI / Swagger opzionale) | Rigido e formale tramite file **WSDL** e schemi **XSD** |
| **Formato dati** | Prevalentemente **JSON** (compatto e veloce) | Solo **XML** (verboso ma con validazione formale stretta) |
| **Quando sceglierlo** | Web App, app mobile, IoT, microservizi, Smart Campus | Sistemi bancari, Pubblica Amministrazione (es. Fatturazione/Cooperazione legacy), transazioni enterprise con WS-Security |

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Fondamento scientifico del Web moderno:** lo stile REST è stato formalizzato nella tesi di dottorato di Roy Fielding e si appoggia direttamente alla semantica standard di HTTP ([IETF RFC 9110 — HTTP Semantics](https://datatracker.ietf.org/doc/html/rfc9110)).
- **Interoperabilità enterprise vs Web:** lo standard W3C definisce SOAP 1.2 su XML per contesti a contratto rigido, mentre la documentazione MDN codifica verbi e status code usati nelle API REST moderne ([W3C SOAP 1.2 Specification](https://www.w3.org/TR/soap12/) · [MDN — HTTP Response Status Codes](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **generatore parametrico** nelle slide LIM (`T6_LIM.html`).

### Livello Base
- **Traccia:** un client invia `GET /api/aule.php?codice=LAB-999`, ma l'aula `LAB-999` non esiste nel database. Quale codice di stato HTTP deve restituire l'API?
- **Indizio:** appartiene alla famiglia `4xx` (risorsa inesistente).
- **Soluzione passo-passo:**
  1. La richiesta è sintatticamente valida, ma la risorsa richiesta non esiste.
  2. Il codice corretto è **`404 Not Found`** accompagnato da un corpo JSON esplicativo (`{"errore":"Aula non trovata"}`).

### Livello Intermedio
- **Traccia:** un operatore clicca due volte per errore su *"Aggiorna soglia CO2 a 950 ppm"* (`PUT /api/soglie.php`) mentre un sensore invia due volte lo stesso pacchetto di nuova lettura (`POST /api/letture.php`). Quale delle due operazioni è **idempotente** e cosa accade sul database?
- **Indizio:** verifica se ripetere la richiesta cambia lo stato finale del database.
- **Soluzione passo-passo:**
  1. **`PUT /api/soglie.php` è idempotente:** la colonna `soglia_co2` vale `950` sia dopo 1 richiesta sia dopo 2.
  2. **`POST /api/letture.php` non è idempotente:** vengono inserite 2 righe distinte nella tabella `letture` con ID diversi.

### Livello Avanzato
- **Traccia:** devi integrare due servizi: (A) un'app mobile per studenti che legge gli avvisi di Smart Campus su rete 4G; (B) un portale di interoperabilità bancaria che richiede firma digitale XML-Signature integrata nel messaggio e contratto formale WSDL. Scegli REST+JSON o SOAP+XML per ciascuno e motiva.
- **Indizio:** confronta peso del payload, vincoli mobili e necessità di standard WS-Security/WSDL.
- **Soluzione passo-passo:**
  1. **Caso A → REST + JSON:** payload compatto, bassa latenza su mobile, caching HTTP e parsing nativo in browser/app.
  2. **Caso B → SOAP + XML:** richiesto dal vincolo formale WSDL/XSD e dalla sicurezza a livello di messaggio (WS-Security).

---

## 5. Laboratorio d'aula a 3 livelli (45 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Scrivi nel tuo repository il file **`API.md`** documentando i 3 endpoint di Smart Campus (`GET /api/aule.php`, `GET/POST /api/letture.php`, `PUT /api/soglie.php`) con metodo, URL e status code attesi (puoi confrontarti alla fine con il contratto completo `codice/API.md`). |
| **Intermedio** | Aggiungi ad `API.md` gli esempi completi di richiesta e risposta JSON per ogni codice di errore (`400`, `401`, `404`, `422`). |
| **Avanzato** | Progetta in `API.md` un quarto endpoint REST `DELETE /api/letture.php?id=<n>` specificando autenticazione, idempotenza (`200`/`204` vs `404`) e confronto tra `401 Unauthorized` e `403 Forbidden`. |

---

## 6. Checklist di verifica finale (T6)

- [ ] So spiegare l'architettura 3-tier di Smart Campus e il significato di **stateless**.
- [ ] Scelgo correttamente verbi HTTP (`GET`, `POST`, `PUT`, `DELETE`) e distinguo quelli **idempotenti**.
- [ ] Conosco il significato dei codici `200`, `201`, `204`, `400`, `401`, `403`, `404`, `405`, `422`, `500`.
- [ ] So confrontare in modo rigoroso **REST+JSON** e **SOAP+XML** in vista dell'Esame di Stato.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Architettura 3-Tier** | Suddivisione del software in 3 livelli distinti: Presentazione (client), Logica applicativa (API/server) e Dati (DB). |
| **Idempotenza** | Proprietà di un metodo HTTP (`GET`, `PUT`, `DELETE`) che produce lo stesso stato finale anche se ripetuto più volte. |
| **OpenAPI / Swagger** | Specifica standard per descrivere endpoint, parametri, schemi JSON e codici di risposta di un'API REST. |
| **REST** | Stile architetturale basato su risorse identificate da URI, verbi HTTP standard e comunicazione stateless. |
| **RPC (Remote Procedure Call)** | Approccio in cui gli URL richiamano verbi/azioni (`cancellaLettura.php`) invece di rappresentare risorse. |
| **SOA (Service-Oriented Architecture)** | Modello architetturale che organizza un sistema in servizi indipendenti comunicanti via rete su interfacce standard. |
| **SOAP** | Protocollo formale basato su buste XML (`Envelope`, `Header`, `Body`) e contratto rigido WSDL/XSD. |
| **Stateless** | Vincolo REST in cui il server non mantiene sessioni client in memoria: ogni richiesta è autosufficiente. |
| **Status Code HTTP** | Codice numerico a 3 cifre che comunica l'esito della richiesta (`2xx` successo, `4xx` errore client, `5xx` errore server). |
| **WSDL / WS-Security** | File XML che descrive formalmente un servizio SOAP (`WSDL`) e standard di sicurezza a livello di messaggio (`WS-Security`). |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[IETF RFC 9110 — HTTP Semantics](https://datatracker.ietf.org/doc/html/rfc9110)** | Primaria | Standard ufficiale vigente di verbi HTTP, sicurezza, idempotenza e codici di stato. | Riferimento univoco per progettare API REST conformi allo standard. | Standard aperto IETF. | **Grado A** |
| **[MDN Web Docs — HTTP Response Status Codes](https://developer.mozilla.org/en-US/docs/Web/HTTP/Reference/Status)** | Primaria | Catalogo tecnico aggiornato di tutte le famiglie 1xx–5xx con casi d'uso reali. | Immediato da consultare durante la progettazione di `API.md`. | Documentazione aperta della comunità Web. | **Grado A** |
| **[W3C — SOAP Version 1.2 Primer](https://www.w3.org/TR/soap12-part0/)** | Primaria | Specifica ufficiale W3C su struttura XML Envelope, Header e Body. | Garantisce un confronto oggettivo e non stereotipato con REST. | Standard internazionale W3C. | **Grado A** |
| **[Fielding (2000) — Architectural Styles and the Design of Network-based Software Architectures (Cap. 5)](https://ics.uci.edu/~fielding/pubs/dissertation/rest_arch_style.htm)** | Secondaria | Opera fondativa che definisce i vincoli architetturali REST (stateless, uniform interface). | Dà profondità teorica eccellente per il Colloquio d'Esame. | Dissertazione accademica storica liberamente accessibile. | **Grado A** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T6*
