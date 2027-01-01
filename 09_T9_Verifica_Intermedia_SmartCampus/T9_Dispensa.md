# T9 — Palestra e Verifica Pratica Intermedia: Modulo Smart Campus

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** OBBLIGATORIO · **Unità / Incontro:** UDA 3 · Verifica · **Durata:** 120 minuti  
> **Prerequisiti:** Moduli T1–T8 (WebSocket Java, Git, REST PHP/XAMPP, Client Java Swing)  
> **Strumenti:** XAMPP, JDK 11+, `gson-2.11.0.jar`, `curl`, VS Code, `codice/verifica-t9-palestra/`  
> **Versione:** v1 — Dispensa Easy-to-Read (Simulazione pubblica · Traccia ufficiale riservata su Drive docente)

---

## 1. Perché questo argomento serve

A metà percorso (fine UDA 3) è il momento di mettere alla prova in autonomia tutto il nucleo operativo di **TPSIT 5ª**: progettare e completare un micro-servizio **REST PHP**, verificarlo con **`curl`**, consumarlo in modo asincrono da **Java Swing** e gestire un evento **WebSocket** thread-safe.

Questa dispensa e la cartella `codice/verifica-t9-palestra/` offrono una **Palestra / Simulazione pubblica** con struttura e griglia di punteggio identiche alla **Verifica Pratica Intermedia ufficiale** (la cui traccia operativa e soluzione restano riservate al docente fino al giorno della prova).

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: Come affrontare la verifica (PRIMA e DOPO)

### PRIMA — Approccio disordinato durante la prova a tempo
- Scrivere PHP, Java e WebSocket tutti insieme senza testare mai un singolo pezzo.
- Dimenticare di avviare MySQL/Apache su XAMPP o ignorare i codici HTTP `401`/`404`.
- Scrivere codice dentro Swing senza `SwingUtilities.invokeLater(...)` e consegnare un file che non compila.

### DOPO — Strategia incrementale in 4 checkpoint verificabili
1. **Minuti 0–40 (Parte A — PHP + `curl`):** completa l'endpoint PHP e dimostra con 3 comandi `curl` che restituisce `200`, `404` e `401`.
2. **Minuti 40–75 (Parte B — Swing `HttpClient`):** compila `javac`, esegui la chiamata `GET` asincrona, deserializza con `Gson` e aggiorna la GUI sull'EDT.
3. **Minuti 75–100 (Parte C — WebSocket):** aggiungi la condizione di allarme sul server WS e verifica il broadcast JSON.
4. **Minuti 100–120 (Parte D — Quesiti stile Esame + Controllo):** rispondi ai 2 quesiti teorici brevi e ricompila tutto prima della consegna.

---

## 3. Struttura della Verifica Pratica Intermedia (100 punti · 120 minuti)

| Parte | Peso | Competenze verificate | Criteri di valutazione oggettivi |
| :--- | :-: | :--- | :--- |
| **Parte A — API REST PHP & Testing `curl`** | **35 pt** | `GET` con filtro + `404`, `POST` protetta da `X-API-Key`/`Bearer` (`401`), PDO Prepared Statement, 3 comandi `curl`. | Codici HTTP esatti (`200`/`201`/`401`/`404`), JSON valido, header `Content-Type`, zero SQL Injection. |
| **Parte B — Client Java Swing (`HttpClient` + `Gson`)** | **30 pt** | Chiamata asincrona `sendAsync()`, deserializzazione `Gson`, aggiornamento sicuro su `SwingUtilities.invokeLater()`. | Compilazione pulita, gestione `200` vs `404`, gestione errori di rete, thread-safety EDT. |
| **Parte C — Evento WebSocket Java** | **20 pt** | Parsing JSON su `SmartCampusWsServer`, controllo soglia, broadcast thread-safe di allarme con `report_md`. | Nessun crash su JSON malformato o client disconnesso, contratto JSON rispettato. |
| **Parte D — 2 Quesiti Architetturali (Esame)** | **15 pt** | (1) Perché WebSocket vs Socket TCP raw + handshake `101`; (2) Confronto `REST+JSON` vs `SOAP+XML`. | Lessico tecnico preciso, sintesi chiara, esempi pertinenti. |

**Scala di conversione trasparente:** `<45 = 4` · `45–54 = 5` · `55–59 = 5.5` · `60–67 = 6` · `68–75 = 7` · `76–83 = 8` · `84–91 = 9` · `92–95 = 9.5` · `96–100 = 10`. Nelle slide LIM (`T9_LIM.html`) sono integrati il **Timer Countdown da 120 minuti con fasi checkpoint** e il **Calcolatore live Punteggio → Voto**.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Valutazione autentica e trasparenza dei criteri:** esplicitare in anticipo rubriche, pesi e simulazioni aumenta l'autoregolazione e riduce l'ansia da prestazione senza abbassare il rigore tecnico ([MIM — Linee guida Istituti Tecnici, Indirizzo Informatica e Telecomunicazioni](https://www.mim.gov.it/)).
- **Testing incrementale per componenti:** isolare e verificare prima il backend (`curl`), poi il client (`javac`), ricalca la pratica professionale del *smoke testing* continuo ([IETF RFC 9110 — HTTP Semantics](https://datatracker.ietf.org/doc/html/rfc9110)).

---

## 4. Traccia della Simulazione Pubblica (Palestra `codice/verifica-t9-palestra/`)

### Parte A — Endpoint `palestra_aule_starter.php` (35 pt)
- **Consegna:** completa i 3 `TODO` in `codice/verifica-t9-palestra/palestra_aule_starter.php`:
  1. `GET ?codice=LAB-INFO-2`: esegui query PDO su `aule`; restituisci `404` se inesistente, `200` se trovata.
  2. `POST`: proteggi la rotta con `sc_require_token()` (atteso `401` senza token).
  3. `POST` con body `{"aula":"LAB-INFO-2","stato":"ALLARME"}`: valida che `stato` sia tra `OK`, `ALLARME`, `OFFLINE`, aggiorna `aule` con Prepared Statement e rispondi `200` (o `422` se non valido).
- **Verifica `curl` attesa:** esegui 3 comandi `curl -i` che producano `200`, `404` e `401`.

### Parte B — Client `PalestraSwingStarter.java` (30 pt)
- **Consegna:** compila ed estendi `codice/verifica-t9-palestra/PalestraSwingStarter.java` aggiungendo un pulsante **"Segna OFFLINE (POST)"** che invia `POST` con header `X-API-Key` usando `HttpClient.sendAsync()` e mostra l'esito HTTP nella `JTextArea` tramite `SwingUtilities.invokeLater(...)`.

### Parte C — Evento WebSocket (20 pt)
- **Consegna:** in `SmartCampusWsServer.java`, aggiungi una soglia di avviso precoce (*pre-allarme*): quando `valore > soglia * 0.85` ma `<= soglia`, invia `tipo = "PRE_ALLARME"` con `report_md` dedicato.

### Parte D — 2 Quesiti di allenamento stile Esame (15 pt)
1. Spiega in massimo 8 righe perché un browser usa WebSocket invece di Socket TCP raw e quali header caratterizzano lo stato `101 Switching Protocols`.
2. Costruisci una tabella a 4 righe che confronta `REST+JSON` e `SOAP+XML` indicando un caso reale per ciascuno.

---

## 5. Allenamento guidato in aula a 3 livelli (120 minuti)

| Livello | Percorso di preparazione alla verifica |
| :--- | :--- |
| **Base (obiettivo ≥ 6)** | Completa Parte A (`TODO 1` e `TODO 2`), compila ed esegui la lettura `GET` di `PalestraSwingStarter.java` e rispondi ai 2 quesiti della Parte D. |
| **Intermedio (obiettivo 7–8)** | Completa tutti e 3 i `TODO` PHP + validazione `422`, aggiungi il bottone `POST` su Swing con `X-API-Key` e testa tutti i casi con `curl`. |
| **Avanzato (obiettivo 9–10)** | Completa anche Parte C (`PRE_ALLARME` su WebSocket), verifica `WsEndToEndTest` e documenta i 3 comandi `curl` in un breve `TEST_REPORT.md`. |

---

## 6. Checklist pre-consegna (T9)

- [ ] Tutti i file PHP passano `php -l` senza errori di sintassi e usano solo PDO Prepared Statements.
- [ ] Tutti i file Java compilano puliti con `javac -cp "...gson-2.11.0.jar"`.
- [ ] Ho testato i casi negativi (`401`, `404`, `422`) oltre ai casi positivi (`200`, `201`).
- [ ] Ogni aggiornamento dell'interfaccia Java Swing è protetto da `SwingUtilities.invokeLater(...)`.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Caso negativo (test)** | Prova mirata a verificare che il sistema respinga correttamente errori e accessi non autorizzati (`401`, `404`, `422`). |
| **Checkpoint incrementale** | Traguardo intermedio a tempo in cui compili e testi un singolo componente prima di passare al successivo. |
| **EDT (Event Dispatch Thread)** | Thread grafico di Java Swing su cui eseguire ogni modifica della GUI tramite `SwingUtilities.invokeLater(...)`. |
| **Endpoint REST** | Indirizzo URL di un micro-servizio (`aule.php`, `letture.php`, `soglie.php`) che risponde in JSON a metodi HTTP precisi. |
| **Linting (`php -l`)** | Controllo automatico della sintassi PHP da terminale per scovare errori prima di eseguire le richieste HTTP. |
| **Pre-allarme (`PRE_ALLARME`)** | Evento WebSocket di avviso preventivo emesso quando una misura supera l'85% della soglia prima dello sforamento. |
| **Prepared Statement (PDO)** | Query SQL parametrizzata che impedisce a input esterni di alterare la struttura del comando SQL. |
| **Smoke Test** | Batteria rapida di controlli automatici (`curl` / `WsEndToEndTest`) che verifica il funzionamento essenziale dello stack. |
| **Starter (scheletro codice)** | File iniziale predisposto con segnaposto `TODO` da completare e compilare durante la prova pratica. |
| **Valutazione autentica** | Verifica basata su compiti realistici e su una griglia trasparente di criteri e punteggi condivisi in anticipo. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[IETF RFC 9110 — HTTP Semantics](https://datatracker.ietf.org/doc/html/rfc9110)** | Primaria | Riferimento normativo per la correttezza di metodi e status code verificati in Parte A e D. | Consente criteri di correzione oggettivi e non ambigui. | Standard aperto IETF. | **Grado A** |
| **[Oracle JDK 21 — java.net.http.HttpClient](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/HttpClient.html)** | Primaria | Riferimento ufficiale per `HttpRequest`, `sendAsync` e `HttpResponse` in Parte B. | Riproducibilità esatta su qualsiasi laboratorio con JDK 11+. | Documentazione primaria Oracle. | **Grado A** |
| **[IETF RFC 6455 — The WebSocket Protocol](https://datatracker.ietf.org/doc/html/rfc6455)** | Primaria | Base normativa per Parte C e Quesito 1 della Parte D. | Verifica la padronanza terminologica richiesta al Colloquio. | Standard aperto IETF. | **Grado A** |
| **[Manuale Tecnico di Informatica — Riferimenti 2026](https://github.com/Amarte81/informatica-5-manuale-maturita-2026)** | Secondaria | Raccordo diretto con sintassi PHP 8+, PDO e criteri di Seconda Prova. | Supporta il ripasso trasversale tra Informatica e TPSIT. | Triangolato con PHP Manual e RFC IETF. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T9*
