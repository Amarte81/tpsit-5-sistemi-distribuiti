# T1 — Dai Socket TCP ai WebSocket: Handshake RFC 6455

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** OBBLIGATORIO · **Unità / Incontro:** UDA 1 · Real-Time · **Durata:** 120 minuti  
> **Prerequisiti:** Socket TCP concorrenti in Java (`ServerSocket`, `Socket`, `Thread`, `Semaphore`) e basi di JSON  
> **Strumenti:** JDK 11+, IDE Java / VS Code, Browser DevTools, LIM  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Nei moduli precedenti hai costruito server concorrenti in Java usando **`ServerSocket`** e **`Socket` TCP**. Un client Java può collegarsi direttamente a quel server, ma un **browser web no**. Per ragioni di sicurezza, il browser blocca le connessioni TCP grezze e consente solo protocolli web controllati.

In questo modulo scopri come il protocollo **WebSocket (RFC 6455)** risolve questo limite. Un WebSocket nasce come una normale richiesta **HTTP/1.1** e poi si trasforma in un canale **TCP full-duplex persistente**. Imparerai a leggere e calcolare l'**handshake `101 Switching Protocols`** e a farlo funzionare su un normale `ServerSocket` Java.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — Socket TCP proprietario (isolato dal browser)
```java
// Protocollo testuale artigianale su TCP puro (es. Monitor allarmi)
ServerSocket server = new ServerSocket(8080);
Socket s = server.accept();
// Funziona solo con client Java scritti ad hoc:
// da Chrome/Firefox NON puoi fare "new TcpSocket('localhost', 8080)"!
```
- **Nessun accesso dal browser:** per ragioni di sandbox, JavaScript nel browser vieta i socket TCP grezzi.
- **Problemi con proxy e firewall:** le reti aziendali e scolastiche filtrano spesso porte TCP non standard.
- **Framing fragile:** con `readLine()` un carattere `\n` dentro un messaggio rompe il protocollo.

### DOPO — WebSocket standard (RFC 6455) con HTTP Upgrade
```http
GET / HTTP/1.1
Host: localhost:8089
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
Sec-WebSocket-Version: 13
```
Il server verifica la chiave e risponde con lo stato **`101 Switching Protocols`**:
```http
HTTP/1.1 101 Switching Protocols
Upgrade: websocket
Connection: Upgrade
Sec-WebSocket-Accept: s3pPLMBiTxaQ9kYGzzhZRbK+xOo=
```
- **Interoperabilità immediata:** lo stesso server Java parla con browser Web, app desktop Java Swing e client mobile.
- **Bidirezionale in tempo reale:** dopo l'handshake, client e server si inviano **frame** binari o testuali in qualsiasi momento.
- **Overhead minimo:** un frame WebSocket aggiunge appena **2–14 byte** di intestazione, contro centinaia di byte per ogni richiesta HTTP ripetuta.

---

## 3. Concetti chiave e metodo operativo

### 3.1 I 4 passi dell'Handshake RFC 6455
1. **Connessione TCP:** il client apre una connessione TCP verso `ws://host:porta` (o `wss://` su TLS in produzione).
2. **Richiesta HTTP Upgrade:** il client invia una `GET` con gli header `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Version: 13` e una chiave casuale di 16 byte codificata in Base64 chiamata **`Sec-WebSocket-Key`**.
3. **Calcolo della firma `Sec-WebSocket-Accept`:** il server concatena alla chiave ricevuta una stringa fissa definita dallo standard (il **Magic GUID** `258EAFA5-E914-47DA-95CA-C5AB0DC85B11`), calcola l'hash **SHA-1** e codifica il risultato in **Base64**.
4. **Promozione del canale:** il server invia `HTTP/1.1 101 Switching Protocols` con l'header `Sec-WebSocket-Accept`. Da quel momento la connessione TCP resta aperta e trasporta **frame WebSocket**.

| Elemento RFC 6455 | Che cosa fa | Esempio concreto |
| :--- | :--- | :--- |
| **`Sec-WebSocket-Key`** | Valore casuale Base64 (16 byte) inviato dal client per verificare che il server parli davvero WebSocket. | `dGhlIHNhbXBsZSBub25jZQ==` |
| **Magic GUID** | Costante universale concatenata alla chiave lato server. | `258EAFA5-E914-47DA-95CA-C5AB0DC85B11` |
| **`Sec-WebSocket-Accept`** | Risposta `Base64(SHA-1(Key + GUID))` che dimostra la compatibilità RFC 6455. | `s3pPLMBiTxaQ9kYGzzhZRbK+xOo=` |
| **Frame & Opcode** | Pacchetto binario che incapsula ogni messaggio dopo l'handshake. | `0x1` testo UTF-8 · `0x8` chiusura · `0x9` Ping · `0xA` Pong |
| **Mascheramento (Mask)** | XOR a 4 byte **obbligatorio** sui frame dal client al server per evitare attacchi ai proxy. | `byte[i] = byte[i] ^ mask[i % 4]` |

### 3.2 Anatomia di un frame WebSocket (dopo l'handshake)
Dopo lo stato `101`, il server legge i byte grezzi dal `Socket`:
- **Byte 0:** il bit più significativo è `FIN` (`1` = messaggio completo); gli ultimi 4 bit formano l'**opcode** (`0x1` testo, `0x8` close, `0x9` ping, `0xA` pong).
- **Byte 1:** il bit più significativo è `MASK` (`1` dal client, `0` dal server); i restanti 7 bit indicano la lunghezza del payload (`0..125` byte diretti; `126` = 2 byte successivi; `127` = 8 byte successivi).
- **Byte 2–5 (solo client → server):** chiave di mascheramento di 4 byte.
- **Payload:** byte del messaggio (UTF-8 nel caso di JSON).

### 3.3 L'handshake in Java puro (`codice/ws-java/HandshakeDemoServer.java`)
```java
private static final String WS_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

public static String calcolaAccept(String key) throws Exception {
    MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
    byte[] hash = sha1.digest((key + WS_GUID).getBytes(StandardCharsets.UTF_8));
    return Base64.getEncoder().encodeToString(hash);
}
```
> **Attenzione tecnica:** in `MiniWebSocketServer.java` l'handshake legge gli header byte per byte fino a `\r\n\r\n`, **senza usare `BufferedReader`**. Un `BufferedReader` leggerebbe in anticipo i byte del primo frame binario corrompendo lo stream.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Riduzione drastica dell'overhead di rete:** rispetto al polling HTTP (dove ogni richiesta invia 400–800 byte di header), un frame WebSocket usa da **2 a 14 byte** di intestazione su una singola connessione TCP persistente ([IETF RFC 6455 — The WebSocket Protocol](https://datatracker.ietf.org/doc/html/rfc6455)).
- **Supporto nativo universale:** l'API `WebSocket` è supportata da tutti i browser moderni e direttamente nella libreria standard Java da JDK 11 in poi ([MDN Web Docs — The WebSocket API](https://developer.mozilla.org/en-US/docs/Web/API/WebSockets_API)).

---

## 4. Esempi ed esercizi graduati per difficoltà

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

## 5. Laboratorio d'aula a 3 livelli (60 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Compila ed esegui `codice/ws-java/HandshakeDemoServer.java`. Apri DevTools del browser (`F12 → Console`), esegui `new WebSocket('ws://localhost:8089')` e osserva nella scheda **Network** lo stato **`101 Switching Protocols`** e gli header `Sec-WebSocket-Key` / `Sec-WebSocket-Accept`. |
| **Intermedio** | Verifica nel calcolatore live delle slide (o scrivendo un mini `main` Java) che la chiave dell'esempio RFC 6455 `dGhlIHNhbXBsZSBub25jZQ==` produca esattamente `s3pPLMBiTxaQ9kYGzzhZRbK+xOo=`. |
| **Avanzato** | Modifica `HandshakeDemoServer.java` per respingere con `HTTP/1.1 403 Forbidden` ogni richiesta la cui intestazione `Origin` non inizi con `http://localhost` (difesa di base contro *Cross-Site WebSocket Hijacking*). |

---

## 6. Checklist di verifica finale (T1)

- [ ] So spiegare perché un browser non può aprire un `Socket` TCP grezzo e come WebSocket risolve il problema.
- [ ] Riconosco gli header dell'handshake (`Upgrade: websocket`, `Sec-WebSocket-Key`, `Sec-WebSocket-Accept`) e lo stato `101 Switching Protocols`.
- [ ] So applicare la formula `Base64(SHA-1(Key + Magic GUID))` e decodificare un byte mascherato con XOR.
- [ ] Conosco la differenza tra `ws://` (sviluppo locale) e `wss://` (produzione cifrata su TLS).

---

## 7. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[IETF RFC 6455 — The WebSocket Protocol](https://datatracker.ietf.org/doc/html/rfc6455)** | Primaria | Specifica normativa ufficiale dell'handshake, del Magic GUID, del mascheramento e dei frame. | Fornisce esempi numerici verificabili byte per byte in laboratorio. | Standard aperto IETF, neutrale e autorevole. | **Grado A** |
| **[MDN Web Docs — Writing WebSocket servers](https://developer.mozilla.org/en-US/docs/Web/API/WebSockets_API/Writing_WebSocket_servers)** | Primaria | Spiegazione chiara di handshake, opcode e payload length estesa. | Guida passo-passo direttamente traducibile in Java su `ServerSocket`. | Documentazione aperta della comunità Web. | **Grado A** |
| **[Oracle Java SE Documentation — java.security.MessageDigest](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/security/MessageDigest.html)** | Primaria | Riferimento ufficiale JDK per il calcolo SHA-1 senza librerie esterne. | Esempi riproducibili e compatibili con JDK 11/17/21. | Documentazione ufficiale del linguaggio. | **Grado A** |
| **[Kurose & Ross — Reti di calcolatori e Internet (Cap. 2, Livello Applicazione)](https://gaia.cs.umass.edu/kurose_ross/)** | Secondaria | Inquadramento teorico rigoroso di HTTP, connessioni persistenti e socket TCP. | Ottima base per collegare TPSIT a Sistemi e Reti al Colloquio d'Esame. | Manuale universitario internazionale triangolato con RFC. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T1*
