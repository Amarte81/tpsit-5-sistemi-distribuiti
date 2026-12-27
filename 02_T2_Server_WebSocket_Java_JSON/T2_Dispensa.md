# T2 — Server WebSocket Concorrente in Java con Gson e Messaggi JSON+MD

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 1 · Real-Time · **Durata:** 120 minuti  
> **Prerequisiti:** Modulo T1 (Handshake RFC 6455 e framing WebSocket)  
> **Strumenti:** JDK 11+, `gson-2.11.0.jar`, `MiniWebSocketServer.java`, VS Code / IDE Java  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Nel modulo T1 hai visto come un `ServerSocket` promuove una connessione a WebSocket. In un'applicazione reale come **Smart Campus**, però, decine di sensori e operatori si connettono e si disconnettono nello stesso momento. Servono **concorrenza sicura** e un **contratto dati strutturato**.

In questo modulo costruisci **`SmartCampusWsServer.java`** estendendo la micro-classe didattica **`MiniWebSocketServer.java`** in Java standard (zero JAR WebSocket esterni). Per i messaggi usi il solo **`gson-2.11.0.jar`** già conosciuto nel modulo JSON, trasportando un payload ibrido **JSON + Markdown**.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — ArrayList non sincronizzata e stringhe concatenate a mano
```java
// RISCHIO 1: ConcurrentModificationException se un client si disconnette durante il broadcast!
List<Socket> clients = new ArrayList<>();
// RISCHIO 2: JSON costruito a mano si rompe appena il testo contiene virgolette o \n!
String msg = "{\"aula\":\"" + aula + "\",\"report\":\"" + testoConACapo + "\"}";
```
- Con più thread attivi, iterare su `ArrayList` mentre un altro thread rimuove un client manda in crash il server.
- Concatenare stringhe JSON a mano produce facilmente JSON malformato o vulnerabile a iniezione di campi.

### DOPO — Strutture thread-safe + Gson + `MiniWebSocketServer`
```java
// Strutture thread-safe in java.util.concurrent
private final Set<ClientConnection> clients = new CopyOnWriteArraySet<>();
private final Map<String, Double> soglieCo2 = new ConcurrentHashMap<>();

// Serializzazione sicura con Gson (gestisce escape di \" e \n automaticamente)
MessaggioCampus out = new MessaggioCampus();
out.tipo = "ALLARME_SOGLIA";
out.aula = "LAB-INFO-2";
out.report_md = "### Allarme CO2 — **LAB-INFO-2**\n- Valore: `1350 ppm`";
broadcast(gson.toJson(out));
```
- **`CopyOnWriteArraySet`** e **`ConcurrentHashMap`** eliminano i crash di concorrenza senza bloccare inutilmente le letture.
- **Gson** garantisce JSON valido conforme a RFC 8259 anche con caratteri speciali e testo Markdown su più righe.

---

## 3. Concetti chiave e metodo operativo

### 3.1 Architettura della micro-classe `MiniWebSocketServer.java`
Per non dipendere da librerie esterne o Maven sul PC scolastico, `MiniWebSocketServer` separa il **motore di protocollo** dalla **logica applicativa** usando il pattern *Template Method*:

| Metodo / Componente | Responsabilità | Dove vive |
| :--- | :--- | :--- |
| **`start()` & `handleClient()`** | Accetta connessioni TCP, esegue handshake RFC 6455, decodifica frame, risponde a `PING` con `PONG`. | `MiniWebSocketServer.java` (Java puro) |
| **`ClientConnection.sendText()`** | Metodo `synchronized`: impedisce a due thread di mescolare byte sullo stesso `OutputStream`. | `MiniWebSocketServer.java` |
| **`onOpen(conn)`** | Registra il nuovo client e invia il messaggio JSON `INFO` di benvenuto. | `SmartCampusWsServer.java` |
| **`onMessage(conn, rawJson)`** | Deserializza con `Gson`, smista `TELEMETRIA`, `ISCRIVI`, `AGGIORNA_SOGLIA`. | `SmartCampusWsServer.java` |
| **`onClose(conn)`** | Rimuove il client dalle mappe e libera le risorse in modo pulito. | `SmartCampusWsServer.java` |

### 3.2 Il contratto dati ibrido JSON + Markdown di Smart Campus
Ogni messaggio sulla rete è un oggetto JSON con campi stabili. Il campo **`report_md`** trasporta un breve testo formattato in **Markdown**, pronto per essere visualizzato o esportato:

```json
{
  "tipo": "ALLARME_SOGLIA",
  "aula": "LAB-INFO-2",
  "sensore": "CO2",
  "valore": 1350,
  "unita": "ppm",
  "soglia": 1000,
  "timestamp": "2026-04-14T10:15:30Z",
  "report_md": "### Allarme CO2 — **LAB-INFO-2**\n- Valore rilevato: `1350 ppm` (soglia `1000 ppm`)\n- Azione consigliata: aerare il laboratorio per 10 minuti."
}
```

### 3.3 Gestione difensiva degli errori (`JsonSyntaxException` e `null`)
Un server di rete **non deve mai fidarsi dell'input ricevuto**:
1. Racchiudi `gson.fromJson(rawJson, MessaggioCampus.class)` in un blocco `try / catch (JsonSyntaxException e)`.
2. Controlla sempre `if (msg == null || msg.tipo == null)` prima dello `switch`.
3. Se il messaggio è malformato, invia un JSON di tipo `ERRORE` solo al mittente, mantenendo attivo il server per tutti gli altri client.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Concorrenza senza deadlock:** `CopyOnWriteArraySet` è progettato nella libreria standard Java proprio per scenari *molte letture (broadcast), poche scritture (connessioni/disconnessioni)* ([Oracle Java SE — CopyOnWriteArraySet](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CopyOnWriteArraySet.html)).
- **Interscambio rigoroso:** serializzare DTO tipizzati con Gson rispetta la codifica UTF-8 e l'escape delle stringhe richiesti dallo standard JSON ([IETF RFC 8259 — JSON](https://datatracker.ietf.org/doc/html/rfc8259) · [Google Gson User Guide](https://github.com/google/gson/blob/main/UserGuide.md)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **generatore parametrico** nelle slide LIM (`T2_LIM.html`).

### Livello Base
- **Traccia:** l'aula `LAB-INFO-2` ha soglia CO2 pari a `1000 ppm`. Il server riceve `{"tipo":"TELEMETRIA","aula":"LAB-INFO-2","sensore":"CO2","valore":1180,"unita":"ppm"}`. Quale valore assume il campo `tipo` del messaggio in broadcast?
- **Indizio:** confronta `valore > soglia` nel metodo `gestisciTelemetria`.
- **Soluzione passo-passo:**
  1. `1180 > 1000` è vero (`inAllarme = true`).
  2. Il server imposta `out.tipo = "ALLARME_SOGLIA"` e compila `report_md` con l'avviso di aerazione.
  3. Il messaggio viene serializzato con `gson.toJson(out)` e trasmesso ai client iscritti ad `ALL` o a `LAB-INFO-2`.

### Livello Intermedio
- **Traccia:** ci sono 4 client connessi: C1 (`ALL`), C2 (`LAB-INFO-1`), C3 (`LAB-INFO-2`), C4 (`AULA-MAGNA`). Arriva una lettura per `LAB-INFO-2`. Quali client ricevono il frame WebSocket dal metodo `broadcastFiltrato`?
- **Indizio:** un client riceve il messaggio se il suo filtro è `"ALL"` oppure coincide (case-insensitive) con l'aula dell'evento.
- **Soluzione passo-passo:**
  1. C1 ha filtro `"ALL"` → **riceve**.
  2. C2 ha filtro `"LAB-INFO-1"` → escluso.
  3. C3 ha filtro `"LAB-INFO-2"` → **riceve**.
  4. C4 ha filtro `"AULA-MAGNA"` → escluso. Risultato: **2 client (C1 e C3)**.

### Livello Avanzato
- **Traccia:** perché in `MiniWebSocketServer.ClientConnection` il metodo `sendText()` è marcato `synchronized` anche se `clients` è già un `CopyOnWriteArraySet`?
- **Indizio:** pensa a cosa accade quando due thread sensori diversi invocano `broadcast()` nello stesso millisecondo verso lo stesso client.
- **Soluzione passo-passo:**
  1. `CopyOnWriteArraySet` protegge la **collezione dei client**, ma non l'`OutputStream` del singolo socket.
  2. Senza `synchronized` su `sendText()`, due thread potrebbero scrivere metà frame ciascuno mescolando i byte TCP.
  3. Con `synchronized` sul singolo `ClientConnection`, ogni frame esce integro senza bloccare gli altri client.

---

## 5. Laboratorio d'aula a 3 livelli (60 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Apri `codice/ws-java/`, lancia `avvia_server.bat` e `avvia_simulatore.bat`. Osserva i log `[TELEMETRIA]` e `[ALLARME_SOGLIA]` sulla console e verifica che il test `codice/tests/WsEndToEndTest.java` restituisca `PASS`. |
| **Intermedio** | Aggiungi al server una quinta aula `LAB-RETI` con soglia CO2 iniziale `850 ppm` e verifica che un messaggio JSON di tipo `ISCRIVI` con `"aula":"LAB-RETI"` filtri correttamente gli eventi. |
| **Avanzato** | Aggiungi il supporto al tipo messaggio `STATO_AULE`: quando un client lo invia, il server risponde solo a quel client con un oggetto JSON contenente la mappa aggiornata di tutte le soglie attive (`soglieCo2`). |

---

## 6. Checklist di verifica finale (T2)

- [ ] So compilare ed eseguire `SmartCampusWsServer` usando solo `gson-2.11.0.jar` in `lib/`.
- [ ] So spiegare perché usiamo `CopyOnWriteArraySet`, `ConcurrentHashMap` e `synchronized` su `sendText()`.
- [ ] So progettare e validare un messaggio ibrido JSON + `report_md` gestendo `JsonSyntaxException` e valori `null`.
- [ ] So usare il filtro `ISCRIVI` e il comando `AGGIORNA_SOGLIA` per modificare il comportamento del server a runtime.

---

## 7. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[Oracle Java SE — Package java.util.concurrent](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/package-summary.html)** | Primaria | Riferimento ufficiale su `CopyOnWriteArraySet` e `ConcurrentHashMap`. | Chiarisce garanzie thread-safe e prestazioni in lettura/scrittura. | Documentazione ufficiale del JDK. | **Grado A** |
| **[Google Gson — Official User Guide](https://github.com/google/gson/blob/main/UserGuide.md)** | Primaria | Documentazione ufficiale per serializzazione DTO e gestione `JsonSyntaxException`. | Esempi pronti coerenti con `gson-2.11.0.jar` usato in classe. | Progetto open-source maturo e standard di fatto. | **Grado A** |
| **[IETF RFC 8259 — The JSON Data Interchange Format](https://datatracker.ietf.org/doc/html/rfc8259)** | Primaria | Standard normativo su tipi JSON, stringhe escape e codifica UTF-8. | Evita errori di formattazione nei payload ibridi JSON+Markdown. | Standard aperto IETF. | **Grado A** |
| **[Goetz et al. — Java Concurrency in Practice](https://jcip.net/)** | Secondaria | Testo di riferimento sulla progettazione di server concorrenti sicuri in Java. | Spiega pattern di pubblicazione sicura e confinamento dei lock. | Manuale accademico/professionale triangolato con Oracle Docs. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T2*
