# T12 — Difesa Orale Smart Campus, Capolavoro e Tracce Esame di Stato

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** AVANZATO / EXTRA · **Unità / Incontro:** UDA 5 · Esame & Portfolio · **Durata:** 120 minuti  
> **Prerequisiti:** Completamento del progetto Smart Campus (T1–T11)  
> **Strumenti:** Repository GitHub Smart Campus, LIM, Scheda Capolavoro E-Portfolio  
> **Versione:** v1 — Dispensa Easy-to-Read con rubrica autentica e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Costruire un buon software è solo metà del lavoro: sia al **Colloquio dell'Esame di Stato** sia a un **colloquio tecnico di lavoro**, devi saper **raccontare, motivare e difendere le tue scelte architetturali** in pochi minuti con chiarezza e padronanza.

In questo modulo prepari la **difesa orale di Smart Campus** (5–7 minuti), verifichi il progetto con la **rubrica autentica in 4 dimensioni**, costruisci la **mappa dei collegamenti interdisciplinari** (TPSIT, Informatica, Sistemi e Reti, GPOI, Educazione Civica) e compili la scheda pronta per il **Capolavoro dello Studente (E-Portfolio / Unica)**.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: Come esporre il progetto (PRIMA e DOPO)

### PRIMA — Presentazione descrittiva e frammentata ("ho scritto questo codice...")
- Elencare file e righe di codice senza spiegare quale problema risolve il sistema.
- Dire *"ho usato WebSocket e PHP perché l'ha detto il prof"* senza motivare il confronto con polling o SOAP.
- Andare in crisi se la commissione chiede dove sta la sicurezza, come hai usato Git o come hai verificato l'IA.

### DOPO — Pitch ingegneristico strutturato in 4 atti (6 minuti)
1. **Problema & Architettura (1,5 min):** schema 3-tier di Smart Campus — perché **WebSocket** per gli allarmi live e **REST/JSON** per storico e soglie persistenti.
2. **Demo Live Interoperabile (2 min):** cambio soglia da Java Swing → `PUT` PHP/MySQL → aggiornamento live su WebSocket → allarme simultaneo su Dashboard Web e Console Swing.
3. **Qualità, Git & IA Critica (1,5 min):** mostra 1 Pull Request reale su GitHub, la spunta verde CI (`ci.yml`) e un bug dell'IA scoperto e corretto in `AI_REVIEW_LOG.md`.
4. **Produzione & Collegamenti (1 min):** passaggio da XAMPP locale a container (`docker-compose.yml`) dietro Reverse Proxy `HTTPS`/`WSS` + ponte con Sistemi/Educazione Civica.

---

## 3. Rubrica Autentica, Mappa Colloquio e Capolavoro

### 3.1 Rubrica di Valutazione Autentica — Progetto Filo Rosso *Smart Campus*

| Dimensione (Peso) | Base (6) | Intermedio (7–8) | Avanzato (9–10) |
| :--- | :--- | :--- | :--- |
| **1. Architettura, Protocolli & Interoperabilità (35%)** | WS live + almeno `GET` REST funzionanti su un client con guida. | Interoperabilità completa PHP ↔ Java (WS + REST) su Swing + Web; codici HTTP, Token Auth ed EDT corretti. | Sistema resiliente con filtri/estensioni, contratto JSON+MD coerente e manifest Docker ragionati. |
| **2. Qualità del Codice & Sicurezza Applicativa (25%)** | Codice leggibile senza errori bloccanti sui percorsi base. | Codice modulare, thread-safe su server e Swing, validazione input PDO, segreti esclusi da Git. | Gestione casi limite, CORS mirato, timeout, smoke test ripetibili e CI verde. |
| **3. Git/GitHub Workflow & Documentazione MD (20%)** | Repo con `.gitignore`, alcuni commit comprensibili e `README.md` base. | Branch tematici, Conventional Commits, almeno 1 PR revisionata, `README.md` e `API.md` chiari. | Cronologia Git professionale, conflitti risolti puliti, CI GitHub Actions funzionante. |
| **4. Difesa Orale & Uso Critico dell'IA (20%)** | Espone il flusso generale con lessico semplice; riconosce limiti IA se guidato. | Motiva scelte protocollari (WS vs REST) e documenta una correzione IA in `AI_REVIEW_LOG.md`. | Esposizione fluida stile Maturità con collegamenti spontanei a Informatica, Sistemi e mondo aziendale. |

### 3.2 Mappa Multidisciplinare per il Colloquio d'Esame
- **TPSIT:** evoluzione dai Socket TCP ai WebSocket, interoperabilità PHP/Java Swing/Web, REST vs SOAP, Container, CI/CD e uso critico dell'IA.
- **Informatica:** modello ER minimale (`aule` 1:N `letture`), SQL MySQL 8+, PDO Prepared Statements, transazioni e sicurezza web.
- **Sistemi e Reti:** pila TCP/IP, HTTP `101 Upgrade`, TLS (`HTTPS`/`WSS`), CORS, Reverse Proxy, modelli Cloud IaaS/PaaS/SaaS.
- **GPOI:** ciclo di vita agile/iterativo, Git Flow, gestione dei rischi, qualità e testing.
- **Educazione Civica:** sostenibilità ambientale e salubrità delle aule (monitoraggio CO2 e risparmio energetico), etica e responsabilità umana nell'uso dell'IA (AI Act), protezione dei dati.

### 3.3 Scheda pronta per il Capolavoro dello Studente (E-Portfolio / Unica)
Allega il link al tuo repository GitHub e sintetizza 4 paragrafi brevi (max 150 parole totali):
1. **Il problema reale:** monitorare la qualità dell'aria (CO2) nelle aule scolastiche in tempo reale e conservare lo storico.
2. **Le scelte tecniche:** perché hai combinato Server WebSocket Java puro, Micro-API REST PHP/MySQL e client eterogenei (Swing + Browser).
3. **Il metodo di lavoro:** come hai collaborato su GitHub (branch, Pull Request, CI automatica) e controllato i segreti.
4. **Crescita personale e spirito critico:** un errore reale (o un bug generato dall'IA) che hai scoperto, spiegato e risolto in autonomia.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Allineamento all'Esame di Stato e all'E-Portfolio:** le linee guida ministeriali valorizzano i prodotti autentici interdisciplinari documentati con riflessione metacognitiva nell'E-Portfolio dello studente ([MIM — Linee guida per l'orientamento e Capolavoro](https://unica.istruzione.gov.it/)).
- **Competenza di comunicazione tecnica:** nei colloqui software aziendali, la capacità di spiegare compromessi architetturali (*trade-off*) tramite *System Design* è valutata quanto la scrittura del codice ([Google Engineering Practices — Code Review & Design Docs](https://google.github.io/eng-practices/)).

---

## 4. Allenamento con 3 Domande Critiche da Colloquio (e risposte modello)

### Domanda 1 (Architettura)
- **Quesito:** *"Perché in Smart Campus non hai usato solo REST con polling ogni secondo oppure solo WebSocket senza PHP/MySQL?"*
- **Risposta modello:** Il polling genera migliaia di richieste inutili a dati invariati; d'altra parte WebSocket è perfetto per notificare eventi live ma non gestisce query storiche, filtri SQL o persistenza strutturata. Unire **WebSocket (real-time)** + **REST PHP/MySQL (storico e configurazione)** combina il meglio di entrambi.

### Domanda 2 (Concorrenza e Sicurezza)
- **Quesito:** *"Quali due rischi concreti hai dovuto prevenire nella Console Desktop Java Swing e nelle API PHP?"*
- **Risposta modello:** In Swing ho usato `sendAsync()` + `SwingUtilities.invokeLater()` per evitare blocchi e corruzione dell'Event Dispatch Thread; nelle API PHP ho separato i segreti in `config.php` (escluso da Git), usato `Authorization: Bearer` con `hash_equals()`, CORS controllato e PDO Prepared Statements contro SQL Injection.

### Domanda 3 (Produzione & IA)
- **Quesito:** *"Come passeresti Smart Campus da XAMPP locale alla produzione scolastica, e quale ruolo ha avuto l'IA nello sviluppo?"*
- **Risposta modello:** Impacchettando i 3 servizi (`db`, `api-php`, `ws-java`) con `docker-compose.yml` e volume persistente dietro un Reverse Proxy (Nginx/Caddy) che termina **HTTPS e WSS** su porta 443. L'IA è stata usata solo come supporto a test e review, verificando ogni riga in `AI_REVIEW_LOG.md` perché la paternità del codice è mia.

---

## 5. Attività d'aula: Sessione di Difesa Orale (120 minuti)

| Fase | Tempo | Attività operativa |
| :--- | :-: | :--- |
| **1. Verifica finale repo & demo** | 20 min | Controllo `README.md`, `API.md`, `AI_REVIEW_LOG.md`, CI verde e avvio locale di test. |
| **2. Difesa orale a coppie/singoli** | 80 min | Pitch da 6 minuti + demo live + 2 domande critiche del docente/compagni (valutate con Rubrica 3.1). |
| **3. Consolidamento Capolavoro** | 20 min | Compilazione della scheda E-Portfolio in 4 punti e scelta dei collegamenti per il Colloquio d'Esame. |

---

## 6. Checklist di verifica finale (T12)

- [ ] So presentare l'architettura di Smart Campus in 6 minuti con lessico tecnico preciso.
- [ ] Ho verificato il mio progetto rispetto a tutte e 4 le dimensioni della Rubrica Autentica.
- [ ] So collegare spontaneamente Smart Campus a Informatica, Sistemi e Reti, GPOI ed Educazione Civica.
- [ ] Ho pronta la scheda sintetica e il link GitHub per il Capolavoro dello Studente.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **`AI_REVIEW_LOG.md`** | Diario strutturato in Markdown che documenta bug dell'IA scoperti, patch applicate e decisioni motivate dello studente. |
| **Capolavoro (E-Portfolio)** | Prodotto autentico scelto dallo studente sulla piattaforma ministeriale Unica per valorizzare le competenze maturate. |
| **Demo End-to-End** | Dimostrazione dal vivo dell'intera catena distribuita (Swing ↔ API PHP/MySQL ↔ Server WS Java ↔ Dashboard Web). |
| **Difesa orale (Pitch tecnico)** | Presentazione sintetica (5–7 minuti) che espone problema, architettura, demo, qualità e compromessi del progetto. |
| **Mappa interdisciplinare** | Schema dei collegamenti organici tra il progetto TPSIT e Informatica, Sistemi e Reti, GPOI ed Educazione Civica. |
| **Modello ER (1:N)** | Schema concettuale del database relazionale (in Smart Campus: una riga in `aule` collegata a molte righe in `letture`). |
| **Rubrica autentica** | Griglia di valutazione per dimensioni e livelli (`Base`, `Intermedio`, `Avanzato`) con pesi percentuali dichiarati. |
| **System Design** | Progettazione ragionata dell'architettura software basata su requisiti di latenza, sicurezza, persistenza e scalabilità. |
| **Trade-off (compromesso)** | Scelta ingegneristica motivata tra alternative tecniche confrontandone vantaggi, costi e limiti nel contesto reale. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[MIM / Piattaforma Unica — E-Portfolio e Capolavoro dello Studente](https://unica.istruzione.gov.it/)** | Primaria | Riferimento istituzionale ufficiale per il caricamento e la riflessione sul Capolavoro. | Allinea il progetto TPSIT ai requisiti reali dell'Esame di Stato. | Fonte pubblica ufficiale del Ministero dell'Istruzione e del Merito. | **Grado A** |
| **[MIM — Quadri di riferimento Seconda Prova Informatica e Telecomunicazioni](https://www.mim.gov.it/)** | Primaria | Specifica competenze, nuclei tematici e criteri di valutazione dell'indirizzo. | Guida la preparazione mirata delle argomentazioni tecniche. | Fonte normativa istituzionale. | **Grado A** |
| **[Google Engineering Practices Documentation](https://google.github.io/eng-practices/)** | Secondaria | Linee guida industriali su code review, chiarezza delle PR e comunicazione tecnica. | Prepara gli studenti al linguaggio reale dei colloqui di lavoro. | Risorsa aperta e riconosciuta a livello internazionale. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T12*
