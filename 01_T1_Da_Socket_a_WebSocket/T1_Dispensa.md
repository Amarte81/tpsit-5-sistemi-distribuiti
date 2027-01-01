# T1 — Dai Socket TCP ai WebSocket: Handshake RFC 6455

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** OBBLIGATORIO · **Unità / Incontro:** UDA 1 · Real-Time · **Durata:** 120 minuti  
> **Prerequisiti:** Socket TCP concorrenti in Java (`ServerSocket`, `Socket`, `Thread`) e basi di JSON  
> **Strumenti:** JDK 11+, IDE Java / VS Code, Browser DevTools, LIM  
> **Versione:** v2 — Dispensa Easy-to-Read con **Parte I (Teoria)** e **Parte II (Implementazione passo passo)** + Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Nei moduli precedenti hai costruito server concorrenti in Java usando **`ServerSocket`** e **`Socket` TCP**. Un client Java può collegarsi a quel server, ma un **browser web no**. Per ragioni di sicurezza (sandbox), JavaScript dentro Chrome o Firefox blocca le connessioni TCP grezze.

Senza WebSocket, una pagina Web dovrebbe interrogare il server ogni secondo con continue richieste HTTP (**polling**). Ogni richiesta invia centinaia di byte di intestazioni ripetute, consuma banda e introduce ritardi.

Il protocollo **WebSocket (RFC 6455)** risolve questo limite. La connessione nasce come una normale richiesta **HTTP/1.1** e poi si trasforma in un canale **TCP full-duplex persistente**. In questa dispensa impari:
- nella **Parte I (Teoria)** come funzionano l'handshake `101 Switching Protocols`, i frame binari e il mascheramento XOR;
- nella **Parte II (Implementazione passo passo)** come tradurre ogni concetto in codice Java puro, leggendo e commentando il codice reale del progetto.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

# PARTE I — TEORIA: COME FUNZIONA IL PROTOCOLLO WEBSOCKET

## 2. Confronto pratico: PRIMA e DOPO

Prima di studiare i dettagli del protocollo, confrontiamo i tre approcci possibili per inviare dati in tempo reale.

| Aspetto | Socket TCP grezzo | HTTP Polling classico | WebSocket (RFC 6455) |
| :--- | :--- | :--- | :--- |
| **Accesso dal browser** | Vietato dalla sandbox del browser. | Consentito, ma lento e pesante. | **Nativo** in tutti i browser (`new WebSocket()`). |
| **Direzione dei dati** | Bidirezionale (full-duplex). | Solo richiesta → risposta (il server aspetta il client). | **Full-duplex persistente**: entrambi inviano dati in ogni momento. |
| **Intestazioni per messaggio** | Nessuna (ma framing manuale fragile). | 400–800 byte di header HTTP ad ogni richiesta. | Solo **2–14 byte** di intestazione per ogni frame. |
| **Proxy e firewall** | Porte TCP custom spesso bloccate. | Passa su porte standard 80/443. | Nasce su HTTP/1.1: attraversa proxy e firewall standard. |

### Perché `readLine()` sui Socket TCP grezzi è fragile
Nei vecchi esercizi sui socket TCP, i messaggi terminavano spesso con un carattere di a capo (`\n`). Se però il messaggio contiene un testo su più righe (come un report Markdown) o dati binari, il carattere `\n` spezza il messaggio a metà. **WebSocket risolve il problema alla radice** incapsulando ogni messaggio in un **frame** che dichiara esplicitamente la propria lunghezza in byte.

---

## 3. Ciclo di vita di una connessione WebSocket

Una connessione WebSocket vive in **3 fasi distinte** sullo stesso socket TCP:

```text
  CLIENT (Browser / Java)                         SERVER (Java ServerSocket)
             |                                                |
             |--- 1. Connessione TCP (porta 8089 / 8081) ---->|
             |--- 2. Richiesta HTTP GET (Upgrade: websocket)->|   FASE 1:
             |<-- 3. Risposta HTTP/1.1 101 Switching Prot. ---|   HANDSHAKE
             |                                                |
             |=== 4. Frame mascherato (es. JSON) ============>|   FASE 2:
             |<== 5. Frame non mascherato (es. ALLARME) ======|   SCAMBIO FRAME
             |=== 6. Frame PING (0x9) =======================>|   (FULL-DUPLEX)
             |<== 7. Frame PONG (0xA) ========================|
             |                                                |
             |--- 8. Frame CLOSE (0x8) ---------------------->|   FASE 3:
             |<-- 9. Frame CLOSE (0x8) + chiusura TCP --------|   CHIUSURA PULITA
```

Da notare: **la connessione TCP è sempre la stessa**. Cambia solo il linguaggio parlato sopra quel socket: nei primi millisecondi si parla HTTP/1.1; subito dopo lo stato `101`, si parlano solo **frame binari WebSocket**.

---

## 4. L'Handshake RFC 6455 passo per passo

L'**handshake** ("stretta di mano") è lo scambio iniziale con cui client e server si mettono d'accordo per promuovere la connessione da HTTP a WebSocket.

### Passo 1 — La richiesta HTTP Upgrade del client
Il client apre una connessione TCP verso `ws://host:porta` e invia una normale richiesta HTTP `GET` con alcuni header obbligatori:

```http
GET / HTTP/1.1
Host: localhost:8089
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
Sec-WebSocket-Version: 13
```

Che cosa significa ogni riga?
- **`GET / HTTP/1.1`**: WebSocket richiede almeno HTTP/1.1 (HTTP/1.0 non supporta l'upgrade).
- **`Upgrade: websocket`** e **`Connection: Upgrade`**: chiedono al server di cambiare protocollo su questa connessione.
- **`Sec-WebSocket-Version: 13`**: dichiara la versione dello standard RFC 6455.
- **`Sec-WebSocket-Key`**: è un valore casuale di 16 byte codificato in Base64, generato dal client ad ogni connessione.
- **Riga vuota finale (`\r\n\r\n`)**: segna la fine degli header HTTP.

### Passo 2 — La formula lato server (`Sec-WebSocket-Accept`)
Il server legge `Sec-WebSocket-Key` e dimostra al client di parlare davvero WebSocket calcolando una firma con una formula fissa definita dalla RFC 6455:

```text
Sec-WebSocket-Accept = Base64( SHA-1( Sec-WebSocket-Key + Magic GUID ) )
```

Dove il **Magic GUID** è una costante universale identica in tutti i server WebSocket del mondo:
```text
258EAFA5-E914-47DA-95CA-C5AB0DC85B11
```

#### Esempio numerico svolto (caso ufficiale RFC 6455)
1. Chiave ricevuta dal client: `dGhlIHNhbXBsZSBub25jZQ==`
2. Concatenazione con il Magic GUID:
   `dGhlIHNhbXBsZSBub25jZQ==258EAFA5-E914-47DA-95CA-C5AB0DC85B11`
3. Calcolo dell'hash **SHA-1** (20 byte binari):
   `b3 7a 4f 2c c0 62 4f 16 90 f6 46 06 cf 38 59 45 b2 be c4 ea`
4. Codifica in **Base64** dei 20 byte:
   `s3pPLMBiTxaQ9kYGzzhZRbK+xOo=`

> **Cos'è SHA-1?**  
> **SHA-1** (*Secure Hash Algorithm 1*) è una **funzione di hash**: trasforma qualsiasi testo o file in un'**impronta digitale** fissa di **20 byte (160 bit)**. È **deterministica** (stesso input → stesso hash), **unidirezionale** (non si torna indietro, a differenza di Base64) e ha **effetto valanga** (basta cambiare 1 carattere per stravolgere tutti i 20 byte).

> **Cos'è Base64 (e perché serve qui)?**  
> **Base64** è una **codifica** (non una cifratura!) che trasforma byte binari qualsiasi in **64 caratteri testuali stampabili** (`A–Z`, `a–z`, `0–9`, `+`, `/`, più `=` di riempimento finale). L'hash SHA-1 produce 20 byte binari che potrebbero contenere caratteri non stampabili e rompere gli header HTTP: Base64 raggruppa i bit 6 alla volta e li converte in 28 caratteri sicuri (es. `"Hi"` → `01001000 01101001` → blocchi da 6 bit → `"SGk="`). Chiunque può decodificarlo subito, quindi non protegge i dati.

> **Domanda frequente:** *SHA-1 oggi è insicuro per le password: perché WebSocket lo usa?*  
> Perché `Sec-WebSocket-Accept` **non autentica l'utente** e **non cifra i dati**. Serve solo a evitare che un proxy HTTP vecchio restituisca una risposta salvata in cache, confermando che il server ha capito la richiesta WebSocket. La sicurezza vera in produzione si ottiene incapsulando WebSocket dentro **TLS (`wss://` sulla porta 443)**, come avviene per HTTPS.

### Passo 3 — La risposta `101 Switching Protocols` del server
Il server invia al client questi header HTTP esatti, terminati da una riga vuota (`\r\n\r\n`):

```http
HTTP/1.1 101 Switching Protocols
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Accept: s3pPLMBiTxaQ9kYGzzhZRbK+xOo=
```

Il browser confronta il valore ricevuto con il proprio calcolo locale. Se coincidono, la connessione entra nello stato **OPEN** (`ws.onopen`) e il canale diventa full-duplex.

---

## 5. Anatomia di un Frame WebSocket (dopo l'handshake)

Dopo lo stato `101`, client e server smettono di parlare HTTP e si scambiano **frame** binari. Ogni frame è composto da una piccola intestazione seguita dai dati utili (**payload**).

```text
  Byte 0:  [ FIN (1 bit) | RSV1-3 (3 bit = 000) | OPCODE (4 bit) ]
  Byte 1:  [ MASK (1 bit) | PAYLOAD LEN (7 bit) ]
  Opz.:    [ Lunghezza estesa: 2 byte se len==126, oppure 8 byte se len==127 ]
  Opz.:    [ Masking-Key: 4 byte (PRESENTE SOLO SE MASK == 1, cioè client -> server) ]
  Dati:    [ Payload: lunghezza in byte (es. stringa JSON in UTF-8) ]
```

### I campi fondamentali del frame

| Campo | Dimensione | Significato pratico |
| :--- | :--- | :--- |
| **`FIN`** | 1 bit (bit 7 di Byte 0) | `1` = questo frame è l'ultimo (o unico) del messaggio. `0` = il messaggio continua nel frame successivo. |
| **`OPCODE`** | 4 bit (bit 0–3 di Byte 0) | Tipo di frame: **`0x1`** = testo UTF-8 · **`0x8`** = chiusura (`CLOSE`) · **`0x9`** = `PING` · **`0xA`** = `PONG` · **`0x0`** = continuazione. |
| **`MASK`** | 1 bit (bit 7 di Byte 1) | **`1` obbligatorio** per tutti i frame dal client al server. **`0` obbligatorio** per i frame dal server al client. |
| **`PAYLOAD LEN`** | 7 bit (bit 0–6 di Byte 1) | `0..125`: lunghezza diretta in byte. `126`: leggi i 2 byte successivi (fino a 65.535 byte). `127`: leggi gli 8 byte successivi. |
| **`Masking-Key`** | 4 byte (solo se `MASK=1`) | 4 byte casuali usati per mascherare il payload con l'operatore **XOR (`^`)**. |

### Come funziona il mascheramento XOR (esempio svolto)
Per impedire a vecchi proxy di interpretare male il traffico WebSocket, la RFC 6455 obbliga il **client** a mascherare ogni byte del payload con una chiave casuale di 4 byte (`mask[0..3]`):

```text
byte_mascherato[i] = byte_originale[i] ^ mask[i % 4]
```

L'operatore bit a bit **XOR (`^`)** è reversibile: applicandolo una seconda volta con la stessa chiave si riottiene il byte originale.

**Esempio concreto:** il client invia `"HI"` (`'H' = 0x48`, `'I' = 0x49`) con chiave `mask = [0x12, 0x34, 0x56, 0x78]`.
1. **Lato client (mascheramento):**
   - Byte 0: `0x48 ^ 0x12 = 0x5A`
   - Byte 1: `0x49 ^ 0x34 = 0x7D`
   - Sulla rete viaggiano i byte `[0x5A, 0x7D]`.
2. **Lato server (smascheramento):**
   - Byte 0: `0x5A ^ 0x12 = 0x48` → carattere `'H'`
   - Byte 1: `0x7D ^ 0x34 = 0x49` → carattere `'I'`
   - Il server ricostruisce esattamente `"HI"`.

---

# PARTE II — IMPLEMENTAZIONE PASSO PASSO IN JAVA PURO

Ora traduciamo tutta la teoria della Parte I in codice Java reale, usando **solo classi della libreria standard JDK** (zero JAR esterni). Analizziamo prima il mini-esperimento `codice/ws-java/HandshakeDemoServer.java` e poi i metodi reali del server completo `codice/ws-java/MiniWebSocketServer.java`.

## 6. Passo 1 — Avviare il `ServerSocket` e accettare il client

In `codice/ws-java/HandshakeDemoServer.java` apriamo una normale porta TCP (`8089`) e attendiamo una connessione:

```java
public class HandshakeDemoServer {

    private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    public static void main(String[] args) throws Exception {
        int porta = 8089;
        System.out.println("[T1 Demo] In ascolto su porta " + porta + "...");

        try (ServerSocket server = new ServerSocket(porta);
             Socket client = server.accept()) {

            BufferedReader in = new BufferedReader(
                    new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
            OutputStream out = client.getOutputStream();
```

**Spiegazione passo passo:**
1. **`WS_GUID`**: memorizziamo la costante universale RFC 6455 in un campo `static final`.
2. **`try (ServerSocket ...; Socket client = server.accept())`**: il blocco *try-with-resources* apre il server sulla porta `8089`, attende un client e garantisce la chiusura automatica dei socket al termine.
3. **`client.getOutputStream()`**: ci serve lo stream di byte grezzi per scrivere la risposta HTTP `101` in UTF-8.

---

## 7. Passo 2 — Leggere gli header HTTP ed estrarre `Sec-WebSocket-Key`

Subito dopo l'accettazione, il server legge le righe della richiesta HTTP finché incontra la riga vuota (`""`):

```java
            String secWebSocketKey = null;
            String riga;
            System.out.println("--- Richiesta HTTP ricevuta dal client ---");
            while ((riga = in.readLine()) != null && !riga.isEmpty()) {
                System.out.println(riga);
                if (riga.toLowerCase().startsWith("sec-websocket-key:")) {
                    secWebSocketKey = riga.substring("sec-websocket-key:".length()).trim();
                }
            }

            if (secWebSocketKey == null) {
                out.write("HTTP/1.1 400 Bad Request\r\n\r\n".getBytes(StandardCharsets.UTF_8));
                System.out.println("Richiesta non WebSocket (header Sec-WebSocket-Key mancante).");
                return;
            }
```

**Spiegazione passo passo:**
1. **`while ((riga = in.readLine()) != null && !riga.isEmpty())`**: legge tutti gli header HTTP uno alla volta. Quando arriva la riga vuota (`\r\n\r\n`), il ciclo si ferma.
2. **`riga.toLowerCase().startsWith("sec-websocket-key:")`**: confrontiamo in minuscolo perché in HTTP i nomi degli header sono *case-insensitive*.
3. **`.substring(...).trim()`**: estrae solo il valore Base64 della chiave, eliminando gli spazi iniziali e finali.
4. **Difesa `if (secWebSocketKey == null)`**: se qualcuno apre `http://localhost:8089` come normale pagina web senza header WebSocket, rispondiamo con `400 Bad Request` e chiudiamo.

### Attenzione tecnica: perché nel server vero NON si usa `BufferedReader`
In `HandshakeDemoServer.java` usiamo `BufferedReader` solo per chiarezza, perché la demo si ferma dopo l'handshake e non legge frame. Nel server reale **`codice/ws-java/MiniWebSocketServer.java`**, invece, un `BufferedReader` leggerebbe in anticipo nel proprio buffer anche i primi byte del primo frame WebSocket binario, corrompendo lo stream successivo!

Per questo `performHandshake()` in `MiniWebSocketServer.java` legge **un byte alla volta** direttamente da `InputStream` fino alla sequenza esatta `\r\n\r\n`:

```java
    private boolean performHandshake(InputStream in, OutputStream out) throws Exception {
        ByteArrayOutputStream headerBuf = new ByteArrayOutputStream();
        int prev3 = 0, prev2 = 0, prev1 = 0;
        while (headerBuf.size() < 8192) {
            int cur = in.read();
            if (cur == -1) return false;
            headerBuf.write(cur);
            if (prev3 == '\r' && prev2 == '\n' && prev1 == '\r' && cur == '\n') {
                break;
            }
            prev3 = prev2;
            prev2 = prev1;
            prev1 = cur;
        }
```

**Spiegazione passo passo:**
1. **`headerBuf.size() < 8192`**: limita la dimensione massima degli header a 8 KB per difendersi da attacchi di memoria.
2. **`prev3, prev2, prev1, cur`**: tiene in memoria gli ultimi 4 byte letti; appena riconosce `\r\n\r\n`, esce dal ciclo al byte esatto. Il prossimo byte presente in `in` sarà garantito essere il **Byte 0 del primo frame WebSocket**.

---

## 8. Passo 3 — Calcolare `Sec-WebSocket-Accept` (SHA-1 + Base64)

Ecco il metodo reale di `HandshakeDemoServer.java` che implementa la formula della Sezione 4:

```java
    public static String calcolaAccept(String key) throws Exception {
        MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
        byte[] hash = sha1.digest((key + WS_GUID).getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(hash);
    }
```

**Spiegazione passo passo:**
1. **`MessageDigest.getInstance("SHA-1")`**: ottiene l'algoritmo SHA-1 integrato nella libreria standard Java (`java.security`).
2. **`(key + WS_GUID).getBytes(StandardCharsets.UTF_8)`**: concatena chiave e Magic GUID e li trasforma in un array di byte UTF-8.
3. **`sha1.digest(...)`**: produce l'array di 20 byte dell'impronta SHA-1.
4. **`Base64.getEncoder().encodeToString(hash)`**: converte i 20 byte binari nella stringa Base64 pronta per l'header HTTP.

---

## 9. Passo 4 — Inviare la risposta `HTTP/1.1 101 Switching Protocols`

Ora costruiamo e inviamo la risposta HTTP di promozione del protocollo (da `HandshakeDemoServer.java`):

```java
            String accept = calcolaAccept(secWebSocketKey);
            String risposta =
                    "HTTP/1.1 101 Switching Protocols\r\n" +
                    "Upgrade: websocket\r\n" +
                    "Connection: Upgrade\r\n" +
                    "Sec-WebSocket-Accept: " + accept + "\r\n\r\n";

            out.write(risposta.getBytes(StandardCharsets.UTF_8));
            out.flush();

            System.out.println("--- Risposta HTTP 101 inviata! Connessione promossa a WebSocket ---");
            Thread.sleep(5000);
```

**Spiegazione passo passo:**
1. **`\r\n` (CRLF)**: lo standard HTTP/1.1 richiede `\r\n` al termine di ogni riga, non solo `\n`.
2. **`\r\n\r\n` alla fine**: la riga vuota finale avvisa il browser che gli header HTTP sono finiti.
3. **`out.flush()`**: forza l'invio immediato dei byte sulla rete senza attendere il riempimento del buffer.
4. **`Thread.sleep(5000)`**: nella demo tiene aperto il socket 5 secondi così puoi osservare lo stato `101` e l'evento `onopen` nei DevTools del browser.

---

## 10. Passo 5 — Decodificare un Frame WebSocket in Java

Dopo l'handshake, come fa il server a leggere un messaggio inviato dal client? Vediamo il codice reale dentro `handleClient()` in **`codice/ws-java/MiniWebSocketServer.java`**:

```java
            while (running && conn.isOpen()) {
                int b0 = rawIn.read();
                if (b0 == -1) break;
                int b1 = rawIn.read();
                if (b1 == -1) break;

                boolean fin = (b0 & 0x80) != 0;
                int opcode = b0 & 0x0F;
                boolean masked = (b1 & 0x80) != 0;
                long payloadLen = b1 & 0x7F;

                if (payloadLen == 126) {
                    int h = rawIn.read();
                    int l = rawIn.read();
                    if (h == -1 || l == -1) break;
                    payloadLen = ((h & 0xFF) << 8) | (l & 0xFF);
                } else if (payloadLen == 127) {
                    byte[] lenBytes = readExactly(rawIn, 8);
                    if (lenBytes == null) break;
                    payloadLen = 0;
                    for (byte lb : lenBytes) {
                        payloadLen = (payloadLen << 8) | (lb & 0xFFL);
                    }
                }

                byte[] maskKey = null;
                if (masked) {
                    maskKey = readExactly(rawIn, 4);
                    if (maskKey == null) break;
                }

                byte[] payload = readExactly(rawIn, (int) payloadLen);
                if (payload == null) break;

                if (masked) {
                    for (int i = 0; i < payload.length; i++) {
                        payload[i] = (byte) (payload[i] ^ maskKey[i % 4]);
                    }
                }
```

**Spiegazione passo passo (collega ogni riga allo schema della Sezione 5):**
1. **`b0` e `b1`**: leggono i primi 2 byte fissi del frame. Se `read()` restituisce `-1`, il client ha chiuso il socket e usciamo dal ciclo.
2. **Estrazione dei bit con maschere binarie (`&`)**:
   - `b0 & 0x80` isola il bit più significativo (`10000000` in binario) → flag **`fin`**.
   - `b0 & 0x0F` isola gli ultimi 4 bit (`00001111` in binario) → **`opcode`** (`0x1` testo, `0x8` close, `0x9` ping).
   - `b1 & 0x80` isola il bit **`masked`**.
   - `b1 & 0x7F` isola gli ultimi 7 bit (`01111111`) → **`payloadLen`** (`0..127`).
3. **Lunghezza estesa (`126` e `127`)**: se `payloadLen == 126`, leggiamo 2 byte (`h` alto e `l` basso) e li combiniamo in un numero a 16 bit con shift `<< 8`. Se `127`, leggiamo 8 byte.
4. **`readExactly(rawIn, n)`**: su TCP una singola `in.read(buffer)` può restituire meno byte del richiesto se il pacchetto arriva frammentato. `readExactly` cicla finché ha ricevuto esattamente tutti gli `n` byte:
   ```java
   private static byte[] readExactly(InputStream in, int length) throws IOException {
       byte[] data = new byte[length];
       int offset = 0;
       while (offset < length) {
           int read = in.read(data, offset, length - offset);
           if (read == -1) return null;
           offset += read;
       }
       return data;
   }
   ```
5. **Smascheramento XOR**: se `masked` è vero, leggiamo i 4 byte di `maskKey` e applichiamo `payload[i] ^ maskKey[i % 4]` ad ogni byte del payload. A questo punto `new String(payload, StandardCharsets.UTF_8)` contiene il testo JSON pulito!

---

## 11. Passo 6 — Compilare, eseguire e verificare con il browser

Apri un terminale nella cartella `codice/ws-java/` ed esegui:

```bash
javac HandshakeDemoServer.java
java HandshakeDemoServer
```

Poi apri un browser, premi **`F12`** (DevTools), apri la scheda **Console** e incolla:

```javascript
const ws = new WebSocket("ws://localhost:8089");
ws.onopen = () => console.log("Connessione WebSocket aperta (101 OK)!");
ws.onclose = () => console.log("Connessione chiusa dal server.");
```

Nella scheda **Network → WS** vedrai la richiesta con stato **`101 Switching Protocols`** e gli header `Sec-WebSocket-Key` e `Sec-WebSocket-Accept` identici a quelli stampati dalla console Java.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Riduzione drastica dell'overhead di rete:** rispetto al polling HTTP (400–800 byte di header a richiesta), un frame WebSocket usa da **2 a 14 byte** di intestazione su una singola connessione TCP persistente ([IETF RFC 6455 — The WebSocket Protocol](https://datatracker.ietf.org/doc/html/rfc6455)).
- **Supporto nativo universale:** l'API `WebSocket` è supportata da tutti i browser moderni e direttamente nella libreria standard Java da JDK 11 in poi ([MDN Web Docs — The WebSocket API](https://developer.mozilla.org/en-US/docs/Web/API/WebSockets_API)).

---

## 12. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **generatore parametrico** e il **calcolatore live RFC 6455** nelle slide LIM (`T1_LIM.html`).

### Livello Base
- **Traccia:** un client WebSocket invia un frame di testo contenente `"OK"` (2 byte) con header di 2 byte + 4 byte di maschera. Quanti byte totali viaggiano nel frame e qual è l'opcode?
- **Indizio:** conta `2 byte fissi + 4 byte maschera + lunghezza payload`. L'opcode per testo UTF-8 è fisso nello standard.
- **Soluzione passo-passo:**
  1. Payload `"OK"` = 2 byte (minore di 126, quindi nessun campo lunghezza estesa).
  2. Frame totale = `2 + 4 + 2 = 8 byte`.
  3. L'opcode per frame di testo UTF-8 è `0x1` (con `FIN = 1`, il primo byte è `0x81`).

### Livello Intermedio
- **Traccia:** un server riceve un frame mascherato dal client con chiave `mask = [0x12, 0x34, 0x56, 0x78]` e 2 byte mascherati `[0x5A, 0x7D]`. Decodifica i due caratteri ASCII originali.
- **Indizio:** applica l'operazione bit a bit `XOR (^)` tra ogni byte del payload e `mask[i % 4]`.
- **Soluzione passo-passo:**
  1. Byte 0: `0x5A ^ 0x12 = 0x48` → in decimale `72` → carattere `'H'`.
  2. Byte 1: `0x7D ^ 0x34 = 0x49` → in decimale `73` → carattere `'I'`.
  3. Il messaggio decodificato è `"HI"`.

### Livello Avanzato
- **Traccia:** perché lo standard RFC 6455 usa SHA-1 nell'handshake `Sec-WebSocket-Accept` anche se SHA-1 è oggi considerato insicuro per le firme digitali? E come si garantisce la cifratura vera del traffico WebSocket in produzione?
- **Indizio:** distingui tra *verifica di compatibilità del protocollo* (anti-caching) e *sicurezza crittografica del canale*.
- **Soluzione passo-passo:**
  1. Nell'handshake, `Sec-WebSocket-Accept` **non autentica l'utente** e **non cifra i dati**: serve solo a dimostrare che il server comprende davvero WebSocket e che la risposta non è una cache HTTP di un proxy intermedio.
  2. La riservatezza e l'integrità dei dati in produzione si ottengono incapsulando WebSocket dentro **TLS (`wss://` sulla porta 443)**, esattamente come HTTPS per HTTP.

---

## 13. Laboratorio d'aula a 3 livelli (60 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Compila ed esegui `codice/ws-java/HandshakeDemoServer.java`. Apri DevTools del browser (`F12 → Console`), esegui `new WebSocket('ws://localhost:8089')` e osserva nella scheda **Network** lo stato **`101 Switching Protocols`** e gli header `Sec-WebSocket-Key` / `Sec-WebSocket-Accept`. |
| **Intermedio** | Verifica nel calcolatore live delle slide (o scrivendo un mini `main` Java che chiama `calcolaAccept`) che la chiave `dGhlIHNhbXBsZSBub25jZQ==` produca esattamente `s3pPLMBiTxaQ9kYGzzhZRbK+xOo=`. |
| **Avanzato** | Modifica `HandshakeDemoServer.java` per leggere anche l'header `Origin` e respingere con `HTTP/1.1 403 Forbidden` ogni richiesta la cui origine non inizi con `http://localhost` (difesa di base contro *Cross-Site WebSocket Hijacking*). |

---

## 14. Checklist di verifica finale (T1)

- [ ] So spiegare perché un browser blocca i `Socket` TCP grezzi e come WebSocket supera questo limite.
- [ ] Riconosco gli header dell'handshake (`Upgrade: websocket`, `Sec-WebSocket-Key`, `Sec-WebSocket-Accept`) e lo stato `101 Switching Protocols`.
- [ ] So applicare la formula `Base64(SHA-1(Key + Magic GUID))` e smascherare un byte con XOR.
- [ ] So leggere il codice Java dell'handshake e della decodifica del frame (maschere bit `& 0x80`, `& 0x0F`, `& 0x7F` e `readExactly`).
- [ ] Conosco la differenza tra `ws://` (sviluppo locale) e `wss://` (produzione cifrata su TLS).

---

## 15. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Base64** | Codifica che trasforma byte binari in caratteri ASCII leggibili e sicuri per gli header HTTP. |
| **Frame** | Pacchetto binario WebSocket composto da intestazione compatta (`2–14 byte`), maschera opzionale e payload. |
| **Full-duplex** | Canale bidirezionale in cui client e server trasmettono dati contemporaneamente senza attendere il turno. |
| **Handshake (`101 Upgrade`)** | Scambio iniziale HTTP/1.1 con cui client e server promuovono una connessione TCP a canale WebSocket. |
| **Magic GUID** | Stringa costante (`258EAFA5-E914-47DA-95CA-C5AB0DC85B11`) concatenata alla chiave per calcolare `Sec-WebSocket-Accept`. |
| **Maschere bit (`& 0x80`, `& 0x0F`, `& 0x7F`)** | Operazioni bit a bit in Java per isolare i campi `FIN`, `opcode`, `MASK` e lunghezza payload dai primi due byte del frame. |
| **Mascheramento XOR** | Offuscamento obbligatorio a 4 byte applicato ai frame dal client al server per proteggere i proxy intermedi. |
| **Opcode** | Codice a 4 bit che identifica il tipo di frame WebSocket (`0x1` testo, `0x8` chiusura, `0x9` Ping, `0xA` Pong). |
| **Overhead** | Byte aggiuntivi di controllo (intestazioni) trasmessi oltre ai dati utili del messaggio. |
| **Sandbox del browser** | Ambiente isolato di sicurezza che vieta a JavaScript di aprire socket TCP grezzi arbitrari. |
| **SHA-1** | Funzione di hash a 160 bit (20 byte) usata dallo standard RFC 6455 per generare la firma `Sec-WebSocket-Accept`. |
| **`ws://` vs `wss://`** | Schema WebSocket in chiaro (`ws://`, solo sviluppo locale) contro WebSocket cifrato su TLS (`wss://`, produzione). |

---

## 16. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[IETF RFC 6455 — The WebSocket Protocol](https://datatracker.ietf.org/doc/html/rfc6455)** | Primaria | Specifica normativa ufficiale dell'handshake, del Magic GUID, del mascheramento e dei frame. | Fornisce esempi numerici verificabili byte per byte in laboratorio. | Standard aperto IETF, neutrale e autorevole. | **Grado A** |
| **[MDN Web Docs — Writing WebSocket servers](https://developer.mozilla.org/en-US/docs/Web/API/WebSockets_API/Writing_WebSocket_servers)** | Primaria | Spiegazione chiara di handshake, opcode e payload length estesa. | Guida passo-passo direttamente traducibile in Java su `ServerSocket`. | Documentazione aperta della comunità Web. | **Grado A** |
| **[Oracle Java SE Documentation — java.security.MessageDigest](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/security/MessageDigest.html)** | Primaria | Riferimento ufficiale JDK per il calcolo SHA-1 senza librerie esterne. | Esempi riproducibili e compatibili con JDK 11/17/21. | Documentazione ufficiale del linguaggio. | **Grado A** |
| **[Kurose & Ross — Reti di calcolatori e Internet (Cap. 2, Livello Applicazione)](https://gaia.cs.umass.edu/kurose_ross/)** | Secondaria | Inquadramento teorico rigoroso di HTTP, connessioni persistenti e socket TCP. | Ottima base per collegare TPSIT a Sistemi e Reti al Colloquio d'Esame. | Manuale universitario internazionale triangolato con RFC. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T1*
