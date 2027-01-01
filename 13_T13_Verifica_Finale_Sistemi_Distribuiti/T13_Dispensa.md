# T13 — Palestra e Verifica Finale Completa: Sistemi Distribuiti (stile Esame)

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** OBBLIGATORIO · **Unità / Incontro:** UDA 5 · Verifica Finale · **Durata:** 120 minuti  
> **Prerequisiti:** Intero percorso T1–T12 (WebSocket, Git, REST/SOAP, PHP/Swing, IA critica, Docker/CI/Cloud)  
> **Strumenti:** Foglio / Editor Markdown, codice di riferimento Smart Campus, griglia di autovalutazione  
> **Versione:** v1 — Dispensa Easy-to-Read (Simulazione pubblica · Verifica Finale Ufficiale riservata su Drive docente)

---

## 1. Perché questo argomento serve

Questo modulo conclusivo integra una **Verifica Finale Completa** costruita sul modello della **Seconda Prova e del Colloquio tecnico dell'Esame di Stato**, integrata con scenari reali dal mondo del lavoro (code review IA, Git workflow, Docker Compose e CI/CD).

Come per la verifica intermedia `T9`, questa pagina pubblica una **Palestra / Simulazione completa** su uno scenario parallelo (*Sistema Distribuito di Monitoraggio Serra Idroponica Intelligente*) per allenarti con gli stessi criteri e pesi. La **Verifica Finale Ufficiale** svolta in classe e la relativa griglia/soluzione restano riservate al docente.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: Risposta debole vs Risposta da 10 all'Esame

### PRIMA — Risposta generica e slegata dal contesto
> *"Usiamo WebSocket perché è veloce, PHP con un database, e Docker così funziona meglio sul Cloud."*
- Nessuna giustificazione quantitativa o protocollare, nessuna attenzione a sicurezza, concorrenza o codici HTTP.

### DOPO — Risposta ingegneristica strutturata (stile Seconda Prova / Colloquio)
> *"I 30 sensori in serra pubblicano via **MQTT** (QoS 0 per telemetria periodica, QoS 1 per allarmi) verso un Broker; un bridge inoltra gli eventi live via **WebSocket (`wss://`)** a Dashboard Web e Console Java Swing (aggiornata su **EDT**). Storico e soglie sono gestiti tramite **API REST/JSON stateless** (`GET /api/serre`, `PUT /api/soglie` idempotente protetta da `Authorization: Bearer`). I servizi girano in **Docker Compose** su rete bridge interna con volume persistente MySQL, validati a ogni PR da **GitHub Actions**."*

---

## 3. Struttura della Verifica Finale Completa (100 punti · 120 minuti)

| Sezione | Peso | Nuclei verificati (T1–T12) | Criteri di valutazione |
| :--- | :-: | :--- | :--- |
| **Sezione 1 — Progettazione Architetturale & Protocolli** | **35 pt** | Scelta tra Polling / SSE / WebSocket / MQTT + REST vs SOAP; disegno architettura; definizione di 3 endpoint REST (URI, verbo, status code, JSON+MD). | Coerenza scelte protocollari, corretta idempotenza, contratto JSON pulito, autenticazione stateless. |
| **Sezione 2 — Code Review Critica (Audit IA, Concorrenza & Sicurezza)** | **30 pt** | Analisi di 2 brevi estratti (PHP REST + Java Swing/WS) contenenti bug tipici di LLM: SQLi, CORS `*`, status `200`, segreti hardcoded, violazione EDT o mancato `last` WebSocket. | Individuazione esatta di ogni difetto, spiegazione del rischio e riscrittura corretta e sicura. |
| **Sezione 3 — DevOps, Git Flow & Containerizzazione** | **20 pt** | Lettura/diagnosi di un `docker-compose.yml` (rete interna `db` vs `localhost`, `ports`, `volumes`, `.env`), di un `.github/workflows/ci.yml` e gestione di un conflitto/PR Git. | Padronanza di Container vs VM, persistenza dati, CI automatica e igiene `.gitignore`. |
| **Sezione 4 — Sintesi Orale / Esame (Scelta critica)** | **15 pt** | Domanda aperta di raccordo multidisciplinare (TPSIT + Sistemi e Reti + Educazione Civica: `HTTPS`/`WSS`, Reverse Proxy, IaaS/PaaS/SaaS, responsabilità IA). | Proprietà lessicale, sintesi, collegamenti corretti e argomentati. |

**Scala di conversione trasparente:** `<45 = 4` · `45–54 = 5` · `55–59 = 5.5` · `60–67 = 6` · `68–75 = 7` · `76–83 = 8` · `84–91 = 9` · `92–95 = 9.5` · `96–100 = 10`. Nelle slide LIM (`T13_LIM.html`) sono integrati il **Timer Countdown da 120 minuti con fasi checkpoint** e il **Calcolatore live Punteggio → Voto**.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Coerenza con il modello di Seconda Prova ITIS Informatica:** integrare analisi progettuale, frammenti di codice critico e motivazione delle scelte rispecchia fedelmente i quadri di riferimento ministeriali ([MIM — Quadri di riferimento Seconda Prova](https://www.mim.gov.it/)).
- **Transfer delle competenze nel mondo del lavoro:** combinare *System Design*, *Security Code Review* e lettura di manifest CI/Docker allena esattamente le prove tecniche dei colloqui junior moderni ([OWASP API Security Top 10](https://owasp.org/API-Security/editions/2023/en/0x11-t10/)).

---

## 4. Simulazione Completa Pubblica (Palestra — Scenario *Serra Idroponica*)

### Sezione 1 — Architettura & API REST (35 pt)
Un'azienda agricola gestisce **40 sensori di umidità e pH** in 4 serre. Gli agronomi devono ricevere **allarmi live** su browser e su un'app desktop **Java Swing**, consultare lo storico mensile e modificare le soglie di irrigazione da remoto.
1. Motiva quale combinazione di protocolli scegli tra **Short Polling, SSE, WebSocket, MQTT e REST** (e perché non SOAP/XML in questo scenario).
2. Disegna lo schema architetturale a blocchi indicando i protocolli su ogni freccia.
3. Progetta **3 endpoint REST** (`/api/serre`, `/api/misure`, `/api/soglie`) indicando metodo HTTP, idempotenza, header di sicurezza, codici di stato (`200`, `201`, `401`, `404`, `422`) e un esempio di payload JSON con campo `report_md`.

### Sezione 2 — Audit Codice Generato da IA (30 pt)
Individua e correggi **4 errori critici** nei due brevi estratti seguenti:
```php
// Estratto A (PHP)
header('Access-Control-Allow-Origin: *');
$id = $_GET['serra'] ?? '';
$res = $pdo->query("SELECT * FROM serre WHERE codice = '$id'")->fetch();
if (!$res) { http_response_code(200); echo json_encode(['err' => 'mancante']); exit; }
```
```java
// Estratto B (Java Swing)
private static final String API_KEY = "SERRA-SECRET-2026";
httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
    .thenAccept(r -> lblUmidita.setText(r.body()));
```

### Sezione 3 — Diagnosi `docker-compose.yml` & Git CI (20 pt)
Osserva questi 3 errori in un manifest `docker-compose.yml` consegnato da uno studente e spiega come correggerli:
1. Il servizio `api-php` imposta `DB_HOST: 127.0.0.1` invece del nome del servizio `db`.
2. Il servizio `db` (`mysql:8.4`) non monta alcun volume su `/var/lib/mysql`.
3. Lo studente ha committato il file `.env` con la password reale su GitHub.

### Sezione 4 — Domanda di Raccordo Multidisciplinare (15 pt)
Spiega in massimo 12 righe come metti in produzione il sistema in Cloud (distinguendo **IaaS** vs **PaaS**), quale ruolo svolge il **Reverse Proxy** per abilitare **`HTTPS` e `WSS`**, e perché il principio di **paternità del codice** è essenziale quando si usano assistenti IA.

---

## 5. Allenamento e Autocorrezioni Guidate (120 minuti)

| Livello | Percorso di simulazione in classe o a casa |
| :--- | :--- |
| **Base (obiettivo ≥ 6)** | Svolgi la Simulazione *Serra Idroponica* in 120 minuti usando solo carta/editor e verifica di aver raggiunto almeno 60/100 tramite la checklist. |
| **Intermedio (obiettivo 7–8)** | Scambia la tua simulazione con un compagno per una **peer review** basata sulla griglia 35/30/20/15 e individua 2 punti da rafforzare prima della prova ufficiale. |
| **Avanzato (obiettivo 9–10)** | Trasforma la Sezione 1 e la Sezione 4 della simulazione in una breve esposizione orale da 4 minuti stile Colloquio d'Esame, collegando spontaneamente TPSIT, Informatica e Sistemi e Reti. |

---

## 6. Checklist finale del corso TPSIT 5ª (T13)

- [ ] So progettare da zero un sistema distribuito combinando Real-Time (WS/MQTT) e REST/JSON.
- [ ] Individuo e correggo rapidamente SQLi, CORS `*`, status errati, segreti hardcoded e violazioni EDT Swing.
- [ ] So diagnosticare errori comuni in `Dockerfile`, `docker-compose.yml`, `.gitignore` e `.github/workflows/ci.yml`.
- [ ] So argomentare in modo chiaro, sintetico e rigoroso le scelte tecniche sia per l'Esame sia per il mondo del lavoro.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Audit di sicurezza** | Ispezione sistematica di codice e configurazioni per individuare SQLi, CORS `*`, segreti hardcoded e status errati. |
| **Contratto JSON+MD** | Formato di scambio dati strutturato in JSON che trasporta anche un riepilogo leggibile in Markdown (`report_md`). |
| **Idempotenza (`PUT` vs `POST`)** | Garanzia che ripetere una `PUT` lasci invariato lo stato sul DB, mentre ripetere una `POST` crea nuove risorse. |
| **MQTT vs WebSocket** | MQTT collega sensori IoT tramite Broker Pub/Sub con QoS; WebSocket offre canali full-duplex 1:1 verso browser e Swing. |
| **Peer Review** | Revisione incrociata tra compagni basata sulla griglia oggettiva per individuare lacune prima della prova ufficiale. |
| **Persistenza su volume** | Montaggio di un volume Docker su `/var/lib/mysql` per evitare la perdita dei dati al riavvio del container database. |
| **REST Stateless vs SOAP** | REST+JSON è leggero sopra HTTP per web/mobile/IoT; SOAP+XML impone contratto WSDL/XSD e WS-Security enterprise. |
| **Reverse Proxy TLS (`443`)** | Punto unico di ingresso che cifra il traffico (`HTTPS` e `WSS`) e instrada internamente verso API PHP e Server WS. |
| **Swing EDT (`invokeLater`)** | Meccanismo obbligatorio per aggiornare l'interfaccia grafica Java Swing in modo sicuro dopo chiamate di rete asincrone. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[IETF RFC 6455 & RFC 9110 — WebSocket e HTTP Semantics](https://datatracker.ietf.org/doc/html/rfc9110)** | Primaria | Standard normativi di riferimento per Sezione 1 e Sezione 2 della verifica finale. | Garantiscono parametri oggettivi di correttezza tecnica. | Standard aperti IETF. | **Grado A** |
| **[OWASP API Security Top 10 & LLM Top 10](https://owasp.org/API-Security/editions/2023/en/0x11-t10/)** | Primaria | Base oggettiva per la Sezione 2 (audit di sicurezza API e codice generato da IA). | Fornisce esempi reali di mitigazione immediatamente verificabili. | Fondazione no-profit leader nella sicurezza applicativa. | **Grado A** |
| **[Docker Compose Specification & NIST SP 800-145](https://docs.docker.com/reference/compose-file/)** | Primaria | Riferimento normativo per Sezione 3 (volumi, rete bridge) e Sezione 4 (IaaS/PaaS/SaaS). | Elimina ambiguità terminologiche nella correzione d'Esame. | Documentazione ufficiale e standard pubblico NIST. | **Grado A** |
| **[Manuale Tecnico di Informatica — Riferimenti 2026](https://github.com/Amarte81/informatica-5-manuale-maturita-2026)** | Secondaria | Sintesi trasversale di PDO, sicurezza web, REST e preparazione alla Seconda Prova. | Supporta il ripasso integrato tra Informatica e TPSIT prima degli esami. | Triangolato con RFC IETF, OWASP e PHP Manual. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T13*
