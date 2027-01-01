# T2 — Server WebSocket Concorrente in Java con Gson e Messaggi JSON+MD

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 1 · Real-Time · **Durata:** 120 minuti  
> **Prerequisiti:** Modulo T1 (Handshake RFC 6455 e framing WebSocket)  
> **Strumenti:** JDK 11+, `gson-2.11.0.jar`, `MiniWebSocketServer.java`, VS Code / IDE Java  
> **Versione:** v2 — Dispensa Easy-to-Read con **Parte I (Teoria)** e **Parte II (Implementazione passo passo)** + Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Nel modulo T1 hai visto come un `ServerSocket` gestisce **una sola connessione** e l'handshake RFC 6455. Nel progetto **Smart Campus**, però, si collegano contemporaneamente **più sensori** (che inviano letture CO2 ogni 3 secondi) e **più client** (dashboard Web e console desktop Java Swing).

Per reggere un sistema reale servono tre scelte progettuali precise:
1. **Concorrenza sicura:** più thread lavorano insieme sullo stesso server senza andare in crash e senza corrompere i byte inviati.
2. **Architettura modulare:** separiamo il **motore di protocollo** (`MiniWebSocketServer`) dalla **logica dell'applicazione** (`SmartCampusWsServer`).
3. **Contratto dati strutturato:** tutti i nodi parlano un unico formato **JSON + Markdown**, serializzato con **`gson-2.11.0.jar`** (zero JAR WebSocket esterni).

In questa dispensa trovi:
- nella **Parte I (Teoria)** i concetti di concorrenza, il pattern *Template Method* e il contratto dati JSON + Markdown;
- nella **Parte II (Implementazione passo passo)** il codice reale di `MiniWebSocketServer.java`, `SmartCampusWsServer.java` e `SensoreSimulatore.java`, incorporato e spiegato blocco per blocco.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

# PARTE I — TEORIA: CONCORRENZA, ARCHITETTURA E CONTRATTO DATI

## 2. Confronto pratico: PRIMA e DOPO

| Problema in un server multi-client | PRIMA (approccio fragile) | DOPO (approccio Smart Campus) |
| :--- | :--- | :--- |
| **Elenco dei client connessi** | `ArrayList<Socket>`: se un client si disconnette durante un broadcast, Java lancia `ConcurrentModificationException`. | **`CopyOnWriteArraySet<ClientConnection>`**: letture (broadcast) sempre sicure anche mentre altri thread aggiungono o rimuovono client. |
| **Soglie e filtri condivisi** | `HashMap<String, Double>`: accessi simultanei da più thread corrompono lo stato interno della mappa. | **`ConcurrentHashMap<String, Double>`**: letture e aggiornamenti thread-safe senza bloccare l'intero server. |
| **Scrittura sullo stesso socket** | Due thread chiamano `out.write(...)` nello stesso istante e mescolano i byte di due frame diversi. | **`synchronized` su `ClientConnection.sendText()`**: un solo thread alla volta scrive su quel client, senza rallentare gli altri. |
| **Costruzione del JSON** | Concatenazione manuale di stringhe (`"{\"aula\":\"" + ...`): si rompe appena il testo contiene `"` o `\n`. | **DTO Java + `Gson`**: serializzazione conforme a RFC 8259 con escape automatico di virgolette e a capo. |

---

## 3. Il modello concorrente del server (1 thread per client)

Il server usa il modello classico **multi-thread** che già conosci dai socket TCP:

```text
                       +-----------------------------+
  Client Web 1  ------>| Thread worker ws-client-1   |---+
  Client Swing  ------>| Thread worker ws-client-2   |---+--> Stato condiviso thread-safe:
  Sensore CO2   ------>| Thread worker ws-client-3   |---+    - clients (CopyOnWriteArraySet)
                       +-----------------------------+        - soglieCo2 (ConcurrentHashMap)
                                     ^                        - filtroAulaClient (ConcurrentHashMap)
                                     | accept()
                       +-----------------------------+
                       | Thread main: ServerSocket   |
                       +-----------------------------+
```

### Perché servono tutte e tre le protezioni?
1. **`CopyOnWriteArraySet` per `clients`:** in un server real-time si fa **broadcast moltissime volte** (letture frequenti), mentre connessioni e disconnessioni avvengono di rado (scritture rare). `CopyOnWriteArraySet` crea una nuova copia interna solo sulle scritture, permettendo ai cicli `for` del broadcast di scorrere sempre in sicurezza senza eccezioni.
2. **`ConcurrentHashMap` per `soglieCo2` e `filtroAulaClient`:** un client può cambiare soglia (`AGGIORNA_SOGLIA`) nello stesso millisecondo in cui un sensore invia una lettura (`TELEMETRIA`). `ConcurrentHashMap` garantisce coerenza senza bloccare l'intera mappa.
3. **`synchronized` su `ClientConnection.sendText()`:** `CopyOnWriteArraySet` protegge la *lista*, ma non lo stream TCP del singolo client. Se due sensori scatenano due broadcast nello stesso istante verso lo stesso client, il modificatore `synchronized` sul singolo oggetto `ClientConnection` mette in fila i due invii: ogni frame esce integro e gli altri client non restano bloccati.

---

## 4. Separazione dei compiti: Pattern *Template Method*

Per evitare di mescolare i byte del protocollo WebSocket con le regole delle aule Smart Campus, dividiamo il codice in **due classi** usando l'ereditarietà (pattern *Template Method*):

```text
  +----------------------------------------------------------+
  |   abstract class MiniWebSocketServer (Motore RFC 6455)   |
  |----------------------------------------------------------|
  | - Gestisce ServerSocket, Thread worker, Handshake 101    |
  | - Decodifica frame, gestisce PING/PONG e CLOSE           |
  | - Offre broadcast() e getClients()                       |
  | - Dichiara 3 hook astratti: onOpen / onMessage / onClose |
  +----------------------------------------------------------+
                                ^
                                | extends
  +----------------------------------------------------------+
  |     class SmartCampusWsServer (Logica Applicativa)       |
  |----------------------------------------------------------|
  | - Implementa onOpen(), onMessage(), onClose()            |
  | - Usa Gson per convertire JSON <-> MessaggioCampus       |
  | - Controlla soglie CO2, genera report_md e filtra aule   |
  +----------------------------------------------------------+
```

**Vantaggio pratico:** `MiniWebSocketServer` è un motore pulito in Java standard (zero JAR esterni). Se domani vuoi creare una chat scolastica o un gioco multiplayer, ti basta scrivere una nuova sottoclasse senza toccare mai più i bit dei frame!

---

## 5. Il contratto dati ibrido JSON + Markdown

Un **contratto dati** stabilisce i campi esatti che tutti i client e il server si aspettano. In Smart Campus ogni messaggio è un oggetto JSON che contiene anche un campo **`report_md`** formattato in **Markdown**:
- i **campi strutturati** (`tipo`, `aula`, `sensore`, `valore`, `soglia`) servono alle macchine per filtrare, calcolare grafici e salvare su database;
- il campo **`report_md`** serve all'operatore umano per leggere subito un riepilogo leggibile (titoli, grassetti, elenchi puntati) sulla Dashboard Web o esportarlo come report.

### Esempio completo di messaggio `ALLARME_SOGLIA`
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

### I tipi di messaggio del protocollo Smart Campus

| `tipo` | Direzione | Scopo |
| :--- | :--- | :--- |
| **`INFO`** | Server → Client | Messaggio di benvenuto inviato in `onOpen()` con l'ID univoco del client. |
| **`TELEMETRIA`** | Sensore → Server → Client | Lettura di un sensore (`CO2`, `TEMP`, `RUMORE`). Resta `TELEMETRIA` se `valore <= soglia`. |
| **`ALLARME_SOGLIA`** | Server → Client | Emesso al posto di `TELEMETRIA` quando `valore > soglia`, con azione consigliata in `report_md`. |
| **`ISCRIVI`** | Client → Server | Imposta il filtro d'aula del client (`"ALL"` oppure una singola aula, es. `"LAB-INFO-2"`). |
| **`AGGIORNA_SOGLIA`** | Client → Server → Client | Modifica la soglia CO2 di un'aula a runtime (ammesso solo tra `400` e `5000 ppm`). |
| **`ERRORE`** | Server → Mittente | Segnala un JSON malformato o un parametro non valido **solo al client che ha sbagliato**, senza fermare il server. |

---

# PARTE II — IMPLEMENTAZIONE PASSO PASSO IN JAVA

Ora analizziamo **blocco per blocco** il codice reale del progetto nella cartella `codice/ws-java/`.

## 6. Passo 1 — Il motore riusabile (`MiniWebSocketServer.java`)

### 6.1 Stato del server e ciclo `start()`
Vediamo come `MiniWebSocketServer` accetta le connessioni e crea un thread dedicato per ogni client:

```java
public abstract class MiniWebSocketServer {

    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_PAYLOAD_BYTES = 1024 * 1024; // 1 MB sicurezza didattica

    private final int port;
    private final Set<ClientConnection> clients = new CopyOnWriteArraySet<>();
    private volatile boolean running = false;
    private ServerSocket serverSocket;

    protected abstract void onOpen(ClientConnection conn);
    protected abstract void onMessage(ClientConnection conn, String message);
    protected abstract void onClose(ClientConnection conn);

    public void start() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        System.out.println("[MiniWebSocketServer] Avviato su ws://localhost:" + port);

        while (running) {
            try {
                Socket socket = serverSocket.accept();
                Thread worker = new Thread(() -> handleClient(socket), "ws-client-" + socket.getPort());
                worker.setDaemon(true);
                worker.start();
            } catch (IOException e) {
                if (running) {
                    System.err.println("[MiniWebSocketServer] Errore accept(): " + e.getMessage());
                }
            }
        }
    }
```

**Spiegazione passo passo:**
1. **`abstract class` + 3 metodi `abstract`**: obbliga chi estende la classe (`SmartCampusWsServer`) a definire cosa succede su apertura, messaggio e chiusura.
2. **`volatile boolean running`**: la parola chiave `volatile` garantisce che, quando un altro thread chiama `stop()`, tutti i thread vedano immediatamente `running = false`.
3. **`MAX_PAYLOAD_BYTES = 1024 * 1024`**: protegge la RAM del server rifiutando frame enormi sopra 1 MB.
4. **`new Thread(() -> handleClient(socket), ...)`**: per ogni client accettato da `accept()`, parte un thread indipendente; `setDaemon(true)` evita che thread rimasti appesi impediscano lo spegnimento della JVM.

### 6.2 Invio thread-safe di un frame (`ClientConnection.sendText` e `writeFrame`)
Quando il server deve inviare una stringa JSON a un client, usa la classe interna `ClientConnection`:

```java
    public static class ClientConnection {
        private final String id;
        private final Socket socket;
        private final OutputStream out;

        ClientConnection(Socket socket) throws IOException {
            this.id = UUID.randomUUID().toString().substring(0, 8);
            this.socket = socket;
            this.out = socket.getOutputStream();
        }

        public synchronized void sendText(String text) throws IOException {
            byte[] payload = text.getBytes(StandardCharsets.UTF_8);
            writeFrame(0x1, payload);
        }

        private void writeFrame(int opcode, byte[] payload) throws IOException {
            ByteArrayOutputStream frame = new ByteArrayOutputStream();
            frame.write(0x80 | (opcode & 0x0F)); // FIN=1, RSV=0, opcode

            int len = payload.length;
            if (len <= 125) {
                frame.write(len);
            } else if (len <= 65535) {
                frame.write(126);
                frame.write((len >>> 8) & 0xFF);
                frame.write(len & 0xFF);
            } else {
                frame.write(127);
                for (int shift = 56; shift >= 0; shift -= 8) {
                    frame.write((int) (((long) len >>> shift) & 0xFF));
                }
            }

            frame.write(payload);
            out.write(frame.toByteArray());
            out.flush();
        }
    }
```

**Spiegazione passo passo:**
1. **`id = UUID.randomUUID().toString().substring(0, 8)`**: assegna a ogni client un codice breve univoco (es. `a3f91c2b`), utile nei log e nella mappa dei filtri.
2. **`synchronized void sendText(...)`**: serializza le scritture su questo singolo client, evitando frame corrotti.
3. **`0x80 | (opcode & 0x0F)`**: imposta il bit `FIN = 1` (`0x80`) unito all'opcode (`0x1` testo, `0xA` pong, `0x8` close).
4. **Lunghezza senza maschera**: secondo RFC 6455 il server invia sempre frame **non mascherati** (`MASK = 0`), quindi scrive direttamente `len` (oppure `126` + 2 byte, oppure `127` + 8 byte) e poi il `payload`.

### 6.3 Ciclo di vita del client e gestione opcode (`handleClient`)
Dopo aver decodificato `opcode` e `payload` (visto nel modulo T1), `handleClient()` reagisce in base al tipo di frame e pulisce tutto nel blocco `finally`:

```java
            if (!performHandshake(rawIn, rawOut)) {
                socket.close();
                return;
            }
            conn = new ClientConnection(socket);
            clients.add(conn);
            onOpen(conn);
            // ... lettura e smascheramento frame (vedi T1) ...
                if (opcode == 0x8) { // CLOSE
                    conn.sendClose();
                    break;
                } else if (opcode == 0x9) { // PING -> risponde PONG
                    conn.sendPong(payload);
                } else if (opcode == 0x1) { // TEXT
                    textFragments.reset();
                    textFragments.write(payload);
                    if (fin) {
                        readingText = false;
                        onMessage(conn, textFragments.toString(StandardCharsets.UTF_8));
                        textFragments.reset();
                    } else {
                        readingText = true;
                    }
                }
        } catch (Exception e) {
            // Disconnessione improvvisa o socket chiuso dal client
        } finally {
            if (conn != null) {
                clients.remove(conn);
                conn.closeQuietly();
                onClose(conn);
            }
        }
```

**Spiegazione passo passo:**
1. **`performHandshake` → `clients.add(conn)` → `onOpen(conn)`**: il client entra nel set solo se l'handshake `101` riesce.
2. **Gestione automatica di `CLOSE` (`0x8`) e `PING` (`0x9`)**: il motore risponde `PONG` (`0xA`) ai `PING` e chiude in modo pulito su `CLOSE`, sollevando la sottoclasse da questi dettagli.
3. **Blocco `finally`**: qualunque cosa accada (chiusura normale o cavo di rete staccato), il server rimuove il client da `clients`, chiude il socket e chiama `onClose(conn)` per evitare perdite di memoria.

---

## 7. Passo 2 — Il DTO `MessaggioCampus` e lo stato di `SmartCampusWsServer.java`

Ora passiamo alla sottoclasse applicativa **`codice/ws-java/SmartCampusWsServer.java`**:

```java
public class SmartCampusWsServer extends MiniWebSocketServer {

    private final Gson gson = new Gson();
    private final Map<String, Double> soglieCo2 = new ConcurrentHashMap<>();
    private final Map<String, String> filtroAulaClient = new ConcurrentHashMap<>();

    /** Contratto dati unificato per messaggi in ingresso e in uscita. */
    public static class MessaggioCampus {
        public String tipo;       // TELEMETRIA | ALLARME_SOGLIA | AGGIORNA_SOGLIA | ISCRIVI | INFO
        public String aula;       // es. LAB-INFO-2 oppure ALL
        public String sensore;    // CO2 | TEMP | RUMORE
        public double valore;
        public String unita;
        public double soglia;
        public String timestamp;
        public String report_md;  // Contenuto Markdown annidato dentro il payload JSON
    }

    public SmartCampusWsServer(int port, String apiBaseUrl, String apiToken) {
        super(port);
        this.apiBaseUrl = apiBaseUrl;
        this.apiToken = apiToken;

        // Soglie iniziali di fallback (usate finché XAMPP non è attivo)
        soglieCo2.put("LAB-INFO-1", 1000.0);
        soglieCo2.put("LAB-INFO-2", 1000.0);
        soglieCo2.put("AULA-MAGNA", 900.0);
        soglieCo2.put("LAB-TPSIT", 1000.0);
    }
```

**Spiegazione passo passo:**
1. **`extends MiniWebSocketServer`**: eredita tutto il motore RFC 6455 e passa la porta al costruttore padre con `super(port)`.
2. **`MessaggioCampus`**: è un semplice **DTO** (*Data Transfer Object*). Gson mappa automaticamente ogni campo pubblico Java all'omonima chiave JSON (es. `report_md` ↔ `"report_md"`).
3. **`soglieCo2` e `filtroAulaClient`**: due `ConcurrentHashMap` che associano rispettivamente `nomeAula → sogliaCO2` e `clientId → filtroAula`.

---

## 8. Passo 3 — Apertura e chiusura client (`onOpen` e `onClose`)

```java
    @Override
    protected void onOpen(ClientConnection conn) {
        filtroAulaClient.put(conn.getId(), "ALL");
        System.out.println("[WS+] Client connesso: " + conn.getId() + " (" + conn.getRemoteAddress() + ")");

        MessaggioCampus benvenuto = new MessaggioCampus();
        benvenuto.tipo = "INFO";
        benvenuto.aula = "ALL";
        benvenuto.timestamp = Instant.now().toString();
        benvenuto.report_md = "**Connesso a Smart Campus WebSocket** · Client attivo: `" + conn.getId() + "`";
        try {
            conn.sendText(gson.toJson(benvenuto));
        } catch (IOException ignored) {
        }
    }

    @Override
    protected void onClose(ClientConnection conn) {
        filtroAulaClient.remove(conn.getId());
        System.out.println("[WS-] Client disconnesso: " + conn.getId());
    }
```

**Spiegazione passo passo:**
1. Appena un client si connette, riceve il filtro predefinito **`"ALL"`** (vede eventi di tutte le aule) e un messaggio `INFO` serializzato con `gson.toJson(benvenuto)`.
2. In **`onClose`**, rimuoviamo subito la sua voce da `filtroAulaClient`: senza questa riga, dopo centinaia di connessioni la mappa continuerebbe a crescere in memoria (*memory leak*).

---

## 9. Passo 4 — Ricezione, validazione difensiva e smistamento (`onMessage`)

Un server di rete **non si fida mai** dell'input ricevuto. Guardiamo come `onMessage()` valida e smista ogni comando:

```java
    @Override
    protected void onMessage(ClientConnection conn, String rawJson) {
        MessaggioCampus msg;
        try {
            msg = gson.fromJson(rawJson, MessaggioCampus.class);
        } catch (JsonSyntaxException e) {
            inviaErrore(conn, "JSON non valido: " + e.getMessage());
            return;
        }

        if (msg == null || msg.tipo == null) {
            inviaErrore(conn, "Campo 'tipo' obbligatorio nel payload JSON.");
            return;
        }

        switch (msg.tipo.toUpperCase()) {
            case "ISCRIVI":
                String filtro = (msg.aula == null || msg.aula.isBlank()) ? "ALL" : msg.aula.trim().toUpperCase();
                filtroAulaClient.put(conn.getId(), filtro);
                System.out.println("[WS] Client " + conn.getId() + " filtrato su aula: " + filtro);
                break;

            case "AGGIORNA_SOGLIA":
                if (msg.aula != null && !msg.aula.isBlank() && msg.soglia >= 400 && msg.soglia <= 5000) {
                    String aula = msg.aula.trim().toUpperCase();
                    soglieCo2.put(aula, msg.soglia);
                    msg.aula = aula;
                    msg.timestamp = Instant.now().toString();
                    msg.report_md = "### Soglia aggiornata — **" + aula + "**\n- Nuova soglia CO2: `" + (int) msg.soglia + " ppm`";
                    broadcastFiltrato(aula, gson.toJson(msg));
                } else {
                    inviaErrore(conn, "Soglia CO2 non valida: specifica 'aula' e 'soglia' compresa tra 400 e 5000 ppm.");
                }
                break;

            case "TELEMETRIA":
                gestisciTelemetria(msg);
                break;

            default:
                inviaErrore(conn, "Tipo messaggio non supportato: " + msg.tipo);
        }
    }
```

**Spiegazione passo passo:**
1. **`try { gson.fromJson(...) } catch (JsonSyntaxException e)`**: se un client invia testo corrotto (es. `"{ciao"`), il server non crasha ma invia un JSON di tipo `ERRORE` solo a quel client e fa `return`.
2. **`if (msg == null || msg.tipo == null)`**: previene una `NullPointerException` sullo `switch` se arriva la stringa `"null"` o `"{}"`.
3. **`ISCRIVI`**: salva nella mappa il filtro d'aula scelto dal client (normalizzato in maiuscolo).
4. **`AGGIORNA_SOGLIA`**: valida che la soglia sia fisicamente sensata (`400..5000 ppm`), aggiorna `soglieCo2` e notifica i client interessati.
5. **`TELEMETRIA`**: delega l'elaborazione al metodo `gestisciTelemetria(msg)`.

---

## 10. Passo 5 — Elaborazione telemetria e `broadcastFiltrato`

Ecco il cuore applicativo di Smart Campus: confronta il valore con la soglia, costruisce il report Markdown e trasmette solo ai client iscritti:

```java
    private void gestisciTelemetria(MessaggioCampus msg) {
        if (msg.aula == null || msg.aula.isBlank()) return;
        String aula = msg.aula.trim().toUpperCase();
        String sensore = (msg.sensore == null || msg.sensore.isBlank()) ? "CO2" : msg.sensore.trim().toUpperCase();
        String defaultUnita = "TEMP".equals(sensore) ? "°C" : ("RUMORE".equals(sensore) ? "dB" : "ppm");
        String unita = (msg.unita == null || msg.unita.isBlank()) ? defaultUnita : msg.unita;

        double soglia = "TEMP".equals(sensore) ? 27.0
                : ("RUMORE".equals(sensore) ? 75.0 : soglieCo2.getOrDefault(aula, 1000.0));
        boolean inAllarme = msg.valore > soglia;

        MessaggioCampus out = new MessaggioCampus();
        out.tipo = inAllarme ? "ALLARME_SOGLIA" : "TELEMETRIA";
        out.aula = aula;
        out.sensore = sensore;
        out.valore = msg.valore;
        out.unita = unita;
        out.soglia = soglia;
        out.timestamp = Instant.now().toString();
        out.report_md = inAllarme
                ? "### Allarme " + sensore + " — **" + aula + "**\n"
                  + "- Valore rilevato: `" + msg.valore + " " + unita + "` (soglia `" + soglia + " " + unita + "`)\n"
                  + "- Azione consigliata: aerare il laboratorio per 10 minuti."
                : "### Telemetria " + sensore + " — **" + aula + "**\n"
                  + "- Valore regolare: `" + msg.valore + " " + unita + "`";

        broadcastFiltrato(aula, gson.toJson(out));
    }

    private void broadcastFiltrato(String aulaEvento, String jsonPayload) {
        for (ClientConnection client : getClients()) {
            String filtro = filtroAulaClient.getOrDefault(client.getId(), "ALL");
            if ("ALL".equals(filtro) || filtro.equalsIgnoreCase(aulaEvento)) {
                try {
                    client.sendText(jsonPayload);
                } catch (IOException e) {
                    getClients().remove(client);
                    client.closeQuietly();
                    onClose(client);
                }
            }
        }
    }
```

**Spiegazione passo passo:**
1. **Normalizzazione e default**: se `sensore` o `unita` mancano, il server usa valori predefiniti sensati (`CO2`, `ppm`).
2. **Regola d'allarme (`msg.valore > soglia`)**: se il valore supera strettamente la soglia, `out.tipo` diventa `"ALLARME_SOGLIA"` e `report_md` include l'azione consigliata.
3. **`broadcastFiltrato`**: scorre `getClients()` (il `CopyOnWriteArraySet`) e invia il frame **solo** ai client con filtro `"ALL"` o uguale ad `aulaEvento`. Se un client è caduto (`IOException`), lo rimuove subito e chiude il socket.

---

## 11. Passo 6 — Il simulatore di sensori (`SensoreSimulatore.java`) e avvio

Per testare il server senza sensori hardware, usiamo **`codice/ws-java/SensoreSimulatore.java`**, che sfrutta il client WebSocket **nativo in JDK 11+** (`java.net.http.HttpClient`):

```java
        HttpClient client = HttpClient.newHttpClient();
        WebSocket ws = client.newWebSocketBuilder()
                .buildAsync(URI.create(wsUrl), new WebSocket.Listener() {
                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        System.out.println("[Server -> Simulatore] " + data);
                        return WebSocket.Listener.super.onText(webSocket, data, last);
                    }
                })
                .join();

        while (true) {
            String aula = AULE[rnd.nextInt(AULE.length)];
            int valoreCo2 = 550 + rnd.nextInt(901); // 550..1450 ppm

            SmartCampusWsServer.MessaggioCampus msg = new SmartCampusWsServer.MessaggioCampus();
            msg.tipo = "TELEMETRIA";
            msg.aula = aula;
            msg.sensore = "CO2";
            msg.valore = valoreCo2;
            msg.unita = "ppm";

            ws.sendText(gson.toJson(msg), true).join();
            Thread.sleep(3000);
        }
```

**Spiegazione passo passo:**
1. **`HttpClient.newHttpClient().newWebSocketBuilder().buildAsync(...).join()`**: apre la connessione WebSocket verso `ws://localhost:8081` gestendo automaticamente l'handshake `101` e il mascheramento XOR lato client.
2. **Ciclo `while (true)`**: ogni 3 secondi crea un `MessaggioCampus`, lo serializza con `gson.toJson(msg)` e lo invia con `ws.sendText(..., true)` (`true` significa `FIN = 1`, messaggio completo).

### Compilazione ed esecuzione da terminale (cartella `codice/ws-java/`)
```bash
# Compilazione (su Windows e Linux usa il solo gson-2.11.0.jar)
javac -encoding UTF-8 -cp "lib/gson-2.11.0.jar" MiniWebSocketServer.java SmartCampusWsServer.java SensoreSimulatore.java

# Terminale 1 — Avvio server WebSocket sulla porta 8081 (su Linux usa ":" al posto di ";")
java -cp ".;lib/gson-2.11.0.jar" SmartCampusWsServer

# Terminale 2 — Avvio simulatore di sensori
java -cp ".;lib/gson-2.11.0.jar" SensoreSimulatore
```

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Concorrenza senza deadlock:** `CopyOnWriteArraySet` è progettato nella libreria standard Java proprio per scenari *molte letture (broadcast), poche scritture (connessioni/disconnessioni)* ([Oracle Java SE — CopyOnWriteArraySet](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CopyOnWriteArraySet.html)).
- **Interscambio rigoroso:** serializzare DTO tipizzati con Gson rispetta la codifica UTF-8 e l'escape delle stringhe richiesti dallo standard JSON ([IETF RFC 8259 — JSON](https://datatracker.ietf.org/doc/html/rfc8259) · [Google Gson User Guide](https://github.com/google/gson/blob/main/UserGuide.md)).

---

## 12. Esempi ed esercizi graduati per difficoltà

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

## 13. Laboratorio d'aula a 3 livelli (60 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Apri `codice/ws-java/`, lancia `avvia_server.bat` e `avvia_simulatore.bat`. Osserva i log `[TELEMETRIA]` e `[ALLARME_SOGLIA]` sulla console e verifica che il test `codice/tests/WsEndToEndTest.java` restituisca `PASS`. |
| **Intermedio** | Aggiungi al server una quinta aula `LAB-RETI` con soglia CO2 iniziale `850 ppm` nel costruttore di `SmartCampusWsServer` e verifica che un messaggio JSON di tipo `ISCRIVI` con `"aula":"LAB-RETI"` filtri correttamente gli eventi. |
| **Avanzato** | Aggiungi nello `switch` di `onMessage()` il supporto al tipo messaggio `STATO_AULE`: quando un client lo invia, il server risponde solo a quel client con un oggetto JSON contenente la mappa aggiornata di tutte le soglie attive (`soglieCo2`). |

---

## 14. Checklist di verifica finale (T2)

- [ ] So spiegare il ruolo di `CopyOnWriteArraySet`, `ConcurrentHashMap` e `synchronized` su `sendText()`.
- [ ] Comprendo la separazione tra `MiniWebSocketServer` (motore RFC 6455) e `SmartCampusWsServer` (logica Smart Campus).
- [ ] So leggere passo passo `onOpen()`, `onMessage()`, `gestisciTelemetria()` e `broadcastFiltrato()`.
- [ ] So progettare e validare un messaggio ibrido JSON + `report_md` gestendo `JsonSyntaxException` e valori `null`.
- [ ] So compilare ed eseguire server e simulatore usando il solo `gson-2.11.0.jar` in `lib/`.

---

## 15. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Broadcast** | Invio simultaneo di un messaggio da un server a tutti i client connessi (o a un sottoinsieme filtrato). |
| **`ConcurrentHashMap`** | Mappa chiave-valore thread-safe di `java.util.concurrent` che supporta letture e scritture concorrenti sicure. |
| **`CopyOnWriteArraySet`** | Insieme thread-safe ottimizzato per molte letture (broadcast) e poche modifiche (connessioni/disconnessioni). |
| **Contratto dati** | Schema condiviso di campi, tipi e valori ammessi che client e server rispettano nei messaggi scambiati. |
| **DTO (Data Transfer Object)** | Classe Java leggera con soli campi dati usata da Gson per serializzare e deserializzare oggetti JSON. |
| **Gson** | Libreria Java leggera (`gson-2.11.0.jar`) che converte oggetti Java in stringhe JSON valide e viceversa. |
| **`JsonSyntaxException`** | Eccezione lanciata da Gson quando il testo ricevuto non rispetta la sintassi JSON standard (RFC 8259). |
| **Payload ibrido JSON+MD** | Messaggio JSON strutturato che include un campo stringa (`report_md`) formattato in Markdown. |
| **`synchronized`** | Modificatore Java che garantisce l'accesso esclusivo di un solo thread alla volta a un metodo o risorsa. |
| **Thread-safety** | Proprietà di una classe o struttura dati che rimane coerente e priva di crash con più thread simultanei. |

---

## 16. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[Oracle Java SE — Package java.util.concurrent](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/package-summary.html)** | Primaria | Riferimento ufficiale su `CopyOnWriteArraySet` e `ConcurrentHashMap`. | Chiarisce garanzie thread-safe e prestazioni in lettura/scrittura. | Documentazione ufficiale del JDK. | **Grado A** |
| **[Google Gson — Official User Guide](https://github.com/google/gson/blob/main/UserGuide.md)** | Primaria | Documentazione ufficiale per serializzazione DTO e gestione `JsonSyntaxException`. | Esempi pronti coerenti con `gson-2.11.0.jar` usato in classe. | Progetto open-source maturo e standard di fatto. | **Grado A** |
| **[IETF RFC 8259 — The JSON Data Interchange Format](https://datatracker.ietf.org/doc/html/rfc8259)** | Primaria | Standard normativo su tipi JSON, stringhe escape e codifica UTF-8. | Evita errori di formattazione nei payload ibridi JSON+Markdown. | Standard aperto IETF. | **Grado A** |
| **[Goetz et al. — Java Concurrency in Practice](https://jcip.net/)** | Secondaria | Testo di riferimento sulla progettazione di server concorrenti sicuri in Java. | Spiega pattern di pubblicazione sicura e confinamento dei lock. | Manuale accademico/professionale triangolato con Oracle Docs. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T2*
