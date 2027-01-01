# T4 — Polling, SSE, WebSocket e MQTT: Scegliere il Protocollo Real-Time

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 1 · Real-Time · **Durata:** 60 minuti  
> **Prerequisiti:** Moduli T1–T3 (esperienza pratica con WebSocket e client eterogenei)  
> **Strumenti:** LIM, Quaderno architetturale / Markdown  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Saper scrivere un WebSocket non basta: sia all'**Esame di Stato** sia in **azienda** ti verrà chiesto **quale protocollo scegliere** per un problema reale e perché. Non esiste un protocollo "migliore in assoluto": esiste il protocollo giusto per il vincolo del progetto.

In questo modulo metti a confronto le 4 architetture principali per dati in tempo reale — **HTTP Short/Long Polling**, **Server-Sent Events (SSE)**, **WebSocket** e **MQTT (Publish/Subscribe)** — costruendo una mappa decisionale pronta per il Colloquio e per il mondo IoT/Microservizi.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — Scegliere sempre "HTTP Polling ogni secondo" per inerzia
```javascript
// ANTI-PATTERN: 60 richieste HTTP al minuto per ogni client, anche se non cambia nulla!
setInterval(() => fetch('/api/letture.php'), 1000);
```
- Con **200 client** connessi, il server riceve **200 richieste/secondo** (= 12.000/minuto), il 95% delle quali restituisce gli stessi dati invariati.
- La latenza media di un allarme è metà dell'intervallo di polling e la batteria sui dispositivi mobili si scarica rapidamente.

### DOPO — Scegliere il protocollo in base a direzione, frequenza e dispositivi
- **Dati solo dal server al browser** (ticker prezzi, stato build, feed notifiche) → **SSE (Server-Sent Events)** su HTTP standard.
- **Scambio bidirezionale continuo con browser/desktop** (chat, console interattiva, controllo remoto) → **WebSocket**.
- **Migliaia di sensori IoT a bassa potenza su reti instabili** (Smart Campus hardware reale) → **MQTT** tramite **Broker** e pattern **Publish/Subscribe**, collegato poi a un bridge WebSocket per la dashboard web.

---

## 3. Concetti chiave e metodo operativo

### 3.1 Matrice decisionale dei 4 protocolli Real-Time (da Esame di Stato)

| Protocollo | Direzione | Trasporto & Connessione | Punto di forza | Caso d'uso ideale |
| :--- | :--- | :--- | :--- | :--- |
| **HTTP Short Polling** | Client → Server (pull) | Nuova richiesta HTTP a intervalli fissi | Semplicissimo; funziona ovunque | Aggiornamenti rari (es. ogni 5–10 minuti) |
| **HTTP Long Polling** | Client → Server (pull tenuto aperto) | HTTP tenuto aperto finché arriva un dato, poi riaperto | Fallback su reti che bloccano WebSocket | Sistemi legacy compatibili con HTTP/1.1 |
| **SSE (Server-Sent Events)** | **Server → Client** (push unidirezionale) | Singola risposta HTTP `text/event-stream` | Riconnessione automatica nativa, leggero | Feed live, progress bar, streaming risposte LLM |
| **WebSocket (RFC 6455)** | **Full-duplex** (bidirezionale) | TCP persistente dopo HTTP `101 Upgrade` | Latenza minima, frame da 2 byte, testo/binario | Chat, giochi multiplayer, console operatore live |
| **MQTT (OASIS / ISO 20922)** | **Many-to-Many (Pub/Sub)** via Broker | TCP leggero (header minimo 2 byte) + QoS 0/1/2 | Disaccoppia produttori e consumatori; ideale per IoT | Reti di sensori (ESP32/Arduino), telemetria industriale |

### 3.2 Come funziona MQTT in uno Smart Campus reale (Pillola IoT & Microservizi)
Nel pattern **Publish/Subscribe** di MQTT i sensori non conoscono gli indirizzi IP dei monitor:
1. Tutti si collegano a un nodo centrale chiamato **Broker** (es. Mosquitto).
2. Ogni messaggio ha un **Topic** gerarchico, simile a un percorso di cartelle: `campus/piano1/lab-info-2/co2`.
3. I monitor si iscrivono usando anche **wildcard**: `campus/piano1/+/co2` (`+` = un livello) oppure `campus/#` (`#` = tutti i sottolivelli).
4. **QoS (Quality of Service):** `0` (*at most once*, veloce ma senza garanzia), `1` (*at least once*, consegna garantita con possibili duplicati), `2` (*exactly once*, consegna esatta ma più pesante).

### 3.3 Il ponte naturale verso UDA 3 (Perché serve anche REST!)
WebSocket e MQTT eccellono nello **streaming di eventi live**, ma **non sono pensati per interrogare uno storico di 10.000 letture** o fare ricerche paginate. Per gestire risorse persistenti su database serve l'architettura **REST su HTTP** (UDA 3). Un sistema moderno combina spesso **REST (dati e configurazione) + WebSocket/MQTT (eventi live)**.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Standard IoT internazionale:** MQTT v5.0 è standardizzato da OASIS e ISO/IEC 20922 con header fisso minimo di soli **2 byte**, riducendo drasticamente banda ed energia rispetto a HTTP ([OASIS MQTT Version 5.0 Specification](https://docs.oasis-open.org/mqtt/mqtt/v5.0/mqtt-v5.0.html)).
- **Push unidirezionale leggero sul Web:** lo standard HTML Living Standard definisce `EventSource` (SSE) con riconnessione automatica e `Last-Event-ID` integrati nel browser ([WHATWG HTML Standard — Server-Sent Events](https://html.spec.whatwg.org/multipage/server-sent-events.html)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **generatore parametrico** nelle slide LIM (`T4_LIM.html`).

### Livello Base
- **Traccia:** un sito di notizie vuole inviare aggiornamenti live del risultato di una partita agli utenti sul browser; gli utenti non devono inviare comandi al server su quel canale. Quale protocollo è il più semplice e appropriato tra Short Polling, SSE e WebSocket?
- **Indizio:** la comunicazione è strettamente unidirezionale (solo Server → Browser).
- **Soluzione passo-passo:**
  1. Il client deve solo ricevere eventi dal server, senza traffico inverso continuo.
  2. **SSE (Server-Sent Events)** viaggia su HTTP standard, gestisce da solo la riconnessione e non richiede l'infrastruttura full-duplex di WebSocket.

### Livello Intermedio
- **Traccia:** calcola quante richieste HTTP al minuto riceve un server se **150 dashboard** eseguono Short Polling ogni **2 secondi**. Quante connessioni TCP persistenti servirebbero invece con WebSocket?
- **Indizio:** calcola `richieste/minuto per client = 60 / intervallo_secondi`, poi moltiplica per il numero di client.
- **Soluzione passo-passo:**
  1. Ogni client fa `60 / 2 = 30` richieste HTTP al minuto.
  2. In totale: `150 × 30 = 4.500` richieste HTTP al minuto (75 al secondo!), anche senza nuovi dati.
  3. Con WebSocket bastano **150 connessioni aperte** e il server trasmette frame **solo quando arriva un evento reale**.

### Livello Avanzato
- **Traccia:** in uno Smart Campus con 40 sensori ESP32 a batteria in 3 edifici, i topic MQTT seguono lo schema `campus/<edificio>/<aula>/<sensore>`. Scrivi il filtro topic per ascoltare tutti i sensori di CO2 dell'edificio `nord`, e scegli il livello **QoS** adatto per un allarme incendio rispetto a una lettura di temperatura ogni 5 secondi.
- **Indizio:** usa `+` per sostituire un singolo livello del topic; confronta QoS 0 vs QoS 1/2.
- **Soluzione passo-passo:**
  1. Filtro topic: `campus/nord/+/co2` (il simbolo `+` intercetta qualsiasi aula al terzo livello).
  2. Temperatura periodica ogni 5s → **QoS 0** (se un campione si perde, dopo 5s arriva il successivo; risparmia batteria).
  3. Allarme incendio → **QoS 1** (o **QoS 2** se il ricevitore non è idempotente), per garantire la consegna anche su Wi-Fi instabile.

---

## 5. Laboratorio d'aula a 3 livelli (30 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Compila in coppia la tabella decisionale su 4 casi reali: (a) chat scolastica, (b) dashboard borsa valori solo lettura, (c) 80 sensori umidità in serra, (d) sincronizzazione meteo ogni 30 minuti. |
| **Intermedio** | Disegna in Markdown (o diagramma Mermaid) l'architettura ibrida del tuo Smart Campus reale con sensori hardware **MQTT → Broker → Bridge Java → WebSocket → Browser/Swing**. |
| **Avanzato** | Prepara una mini-risposta orale da 90 secondi in stile Colloquio d'Esame confrontando **Polling vs SSE vs WebSocket vs MQTT** su latenza, banda, direzione e scalabilità. |

---

## 6. Checklist di verifica finale (T4)

- [ ] So calcolare il carico di richieste generato dallo Short Polling e motivare perché non scala.
- [ ] So distinguere chiaramente **SSE** (Server → Client) da **WebSocket** (Full-duplex bidirezionale).
- [ ] Conosco il ruolo di **Broker**, **Topic** (`+` e `#`) e **QoS (0/1/2)** in MQTT.
- [ ] So spiegare perché un'architettura reale affianca **REST (storico/risorse)** a **WebSocket/MQTT (eventi live)**.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Bridge (MQTT → WS)** | Servizio intermedio che riceve messaggi da un Broker MQTT e li inoltra via WebSocket a browser e app desktop. |
| **Broker MQTT** | Server centrale (es. Mosquitto) che smista i messaggi tra chi pubblica e chi si iscrive ai topic. |
| **Disaccoppiamento** | Separazione tra produttori e consumatori di dati: i sensori inviano al Broker senza conoscere gli IP dei client. |
| **Long Polling** | Tecnica HTTP in cui il server trattiene aperta la risposta finché arriva un dato nuovo, poi il client riapre. |
| **MQTT** | Protocollo leggero IoT basato su TCP e modello Publish/Subscribe con header fisso minimo di 2 byte. |
| **Publish / Subscribe** | Modello asincrono in cui i produttori pubblicano eventi su un canale (topic) e gli iscritti li ricevono. |
| **QoS (Quality of Service)** | Livello di garanzia di consegna MQTT: `0` (al massimo una volta), `1` (almeno una volta), `2` (esattamente una). |
| **Short Polling** | Richieste HTTP periodiche inviate dal client a intervalli fissi anche quando i dati sul server restano invariati. |
| **SSE (Server-Sent Events)** | Standard HTTP unidirezionale (`text/event-stream`) per spingere aggiornamenti live solo dal server al browser. |
| **Topic e Wildcard (`+`, `#`)** | Percorso gerarchico dei messaggi MQTT; `+` sostituisce un singolo livello, `#` tutti i sottolivelli. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[OASIS — MQTT Version 5.0 Standard](https://docs.oasis-open.org/mqtt/mqtt/v5.0/mqtt-v5.0.html)** | Primaria | Specifica internazionale ufficiale del protocollo Pub/Sub MQTT, wildcard e QoS. | Definisce in modo rigoroso formato topic e garanzie di consegna. | Standard aperto OASIS / ISO 20922. | **Grado A** |
| **[WHATWG — HTML Living Standard: Server-Sent Events](https://html.spec.whatwg.org/multipage/server-sent-events.html)** | Primaria | Standard normativo di `EventSource` e `text/event-stream`. | Chiarisce gestione riconnessione automatica e confronto con WebSocket. | Standard aperto mantenuto dai vendor dei browser. | **Grado A** |
| **[IETF RFC 6455 — The WebSocket Protocol](https://datatracker.ietf.org/doc/html/rfc6455)** | Primaria | Riferimento ufficiale per l'architettura full-duplex su web. | Permette il confronto oggettivo su overhead e latenza. | Standard aperto IETF. | **Grado A** |
| **[Kleppmann — Designing Data-Intensive Applications (Cap. 4 & 11)](https://dataintensive.net/)** | Secondaria | Analisi ingegneristica di sistemi a eventi, broker e streaming real-time. | Collega i protocolli di rete alle architetture a microservizi moderne. | Testo di riferimento universitario/industriale triangolato con RFC. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T4*
