# T3 — Interoperabilità Live: Client Desktop Java Swing (EDT) e Dashboard Web

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 1 · Real-Time · **Durata:** 180 minuti  
> **Prerequisiti:** Modulo T2 (`SmartCampusWsServer` attivo su `ws://localhost:8081`)  
> **Strumenti:** JDK 11+ (`java.net.http.WebSocket` + Swing), Browser moderno, VS Code  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Un sistema distribuito moderno non impone lo stesso linguaggio a tutti i nodi. Il grande vantaggio di **WebSocket + JSON** è l'**interoperabilità reale**: lo stesso server Java di Smart Campus può servire contemporaneamente una **Dashboard Web nel browser** e una **Console Operatore Desktop in Java Swing**.

In questo modulo colleghi entrambi i client al tuo server sulla porta `8081`. Impari due competenze fondamentali per il lavoro e per l'Esame: usare l'API client **`java.net.http.WebSocket`** nativa di JDK 11+ (zero JAR!) e rispettare la **Single-Thread Rule di Swing** tramite **`SwingUtilities.invokeLater(...)`**.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — Aggiornare Swing dal thread di rete e usare `innerHTML` nel browser
```java
// ERRORE SWING: onText() gira su un thread di rete, NON sull'Event Dispatch Thread!
public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
    lblAllarme.setText(data.toString()); // Rischio freeze, glitch visivi o eccezioni!
    return WebSocket.Listener.super.onText(ws, data, last);
}
```
```javascript
// ERRORE WEB (XSS): inserire testo esterno con innerHTML permette l'esecuzione di script!
feed.innerHTML += `<li>${ev.report_md}</li>`;
```

### DOPO — `SwingUtilities.invokeLater(...)` su desktop e `textContent` su Web
```java
// CORRETTO IN SWING: sposta l'aggiornamento grafico sull'EDT
SwingUtilities.invokeLater(() -> {
    lblUltimoAllarme.setBackground(new Color(254, 226, 226));
    lblUltimoAllarme.setText("ALLARME " + ev.aula + ": " + ev.valore + " " + ev.unita);
});
```
```javascript
// CORRETTO SUL WEB: creazione nodi DOM + textContent (immune a XSS)
const li = document.createElement('li');
li.textContent = `[${ev.tipo}] ${ev.aula}: ${ev.valore} ${ev.unita}`;
feed.prepend(li);
```
- L'interfaccia Swing resta **sempre fluida e reattiva**, senza race condition grafiche.
- La Dashboard Web visualizza i report Markdown in totale **sicurezza anti-XSS**.

---

## 3. Concetti chiave e metodo operativo

### 3.1 Due client eterogenei sullo stesso protocollo

| Aspetto | Client Web (`codice/client-web/app.js`) | Client Desktop (`SmartCampusSwingClient.java`) |
| :--- | :--- | :--- |
| **API usata** | `new WebSocket("ws://localhost:8081")` (nativa browser) | `HttpClient.newHttpClient().newWebSocketBuilder()` (nativa JDK 11+) |
| **Parsing JSON** | `JSON.parse(event.data)` | `gson.fromJson(json, EventoWs.class)` |
| **Modello a eventi** | Event loop single-thread (`open`, `message`, `close`, `error`) | Thread di rete asincrono + **EDT** grafico (`SwingUtilities.invokeLater`) |
| **Frammentazione** | Il browser ricompone già i frame in `event.data` | `onText(..., boolean last)`: accumula in `StringBuilder` finché `last == true`! |

### 3.2 La regola d'oro di Swing: l'Event Dispatch Thread (EDT)
In Java Swing esiste **un solo thread autorizzato a creare e modificare i componenti grafici**: l'**Event Dispatch Thread (EDT)**.
1. **Avvio sicuro:** crea la finestra `JFrame` dentro `SwingUtilities.invokeLater(...)` nel `main`.
2. **Rete fuori dall'EDT:** non eseguire mai operazioni bloccanti di rete dentro un `ActionListener`, altrimenti la finestra si congela (*UI freeze*). Usa `buildAsync(...)` o `sendAsync(...)`.
3. **Ritorno sull'EDT:** dentro le callback asincrone (`onOpen`, `onText`, `onClose`, `onError`), racchiudi sempre `setText()`, `setBackground()` e `addRow()` dentro `SwingUtilities.invokeLater(...)`.

### 3.3 Accumulare i messaggi parziali in `java.net.http.WebSocket`
Un dettaglio tipico da colloquio tecnico su JDK 11+: il metodo `onText(WebSocket ws, CharSequence data, boolean last)` può essere invocato più volte per un singolo messaggio lungo.
```java
@Override
public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
    wsBuffer.append(data);
    if (last) {
        String jsonCompleto = wsBuffer.toString();
        wsBuffer.setLength(0);
        gestisciMessaggioWs(jsonCompleto);
    }
    return WebSocket.Listener.super.onText(ws, data, last);
}
```
Se provassi a fare `gson.fromJson(data.toString(), ...)` ignorando `last`, un messaggio diviso in due frammenti genererebbe `JsonSyntaxException`.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Stabilità delle GUI concorrenti:** la documentazione ufficiale Swing stabilisce che tutti i componenti sono **non thread-safe** e vanno aggiornati esclusivamente sull'Event Dispatch Thread ([Oracle Java Tutorials — Concurrency in Swing](https://docs.oracle.com/javase/tutorial/uiswing/concurrency/dispatch.html)).
- **Zero dipendenze client:** l'API standard `java.net.http.WebSocket` (introdotta in JDK 11) gestisce nativamente handshake, mascheramento, frammentazione e `PING`/`PONG` ([Oracle JDK 21 — java.net.http.WebSocket](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/WebSocket.html)).
- **Prevenzione XSS lato browser:** l'uso di `textContent` al posto di `innerHTML` neutralizza l'esecuzione di tag `<script>` iniettati nei dati di rete ([MDN Web Docs — Node.textContent](https://developer.mozilla.org/en-US/docs/Web/API/Node/textContent)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **generatore parametrico** nelle slide LIM (`T3_LIM.html`).

### Livello Base
- **Traccia:** in un client Java Swing, un bottone chiama `connettiWebSocket()`. Quando arriva un messaggio, il callback `onText` aggiorna `lblStato`. Quale chiamata devi usare per non violare la Single-Thread Rule?
- **Indizio:** usa il metodo statico della classe `javax.swing.SwingUtilities`.
- **Soluzione passo-passo:**
  1. Il callback `onText` gira su un thread del pool `HttpClient`, non sull'EDT.
  2. Racchiudi la modifica in `SwingUtilities.invokeLater(() -> lblStato.setText("Ricevuto"));`.
  3. Swing accoderà la lambda sull'EDT ed eseguirà il ridisegno in sicurezza.

### Livello Intermedio
- **Traccia:** `onText` riceve 2 frammenti consecutivi: prima `{"tipo":"TELEMETRIA",` con `last = false`, poi `"aula":"LAB-INFO-1","valore":720}` con `last = true`. Descrivi passo-passo il contenuto di `wsBuffer` e quando viene chiamato `gson.fromJson`.
- **Indizio:** controlla il parametro booleano `last`.
- **Soluzione passo-passo:**
  1. Alla prima chiamata (`last = false`), `wsBuffer` contiene `{"tipo":"TELEMETRIA",` e `gson.fromJson` **non** viene chiamato.
  2. Alla seconda chiamata (`last = true`), `wsBuffer` contiene l'intero JSON valido `{"tipo":"TELEMETRIA","aula":"LAB-INFO-1","valore":720}`.
  3. Il codice estrae la stringa, azzera `wsBuffer.setLength(0)` e chiama `gson.fromJson`.

### Livello Avanzato
- **Traccia:** un sensore malevolo o compromesso invia `"report_md": "<img src=x onerror=alert('XSS')>"`. Spiega cosa succede nella Dashboard Web se usi `li.innerHTML = ev.report_md` rispetto a `li.textContent = ev.report_md`.
- **Indizio:** confronta interpretazione HTML del browser contro testo puro.
- **Soluzione passo-passo:**
  1. Con `innerHTML`, il browser crea il tag `<img>`, fallisce il caricamento di `x` ed esegue il codice JavaScript `alert('XSS')` (o furto del token in memoria!).
  2. Con `textContent` (come in `codice/client-web/app.js`), il browser mostra i caratteri letterali `<img ...>` come testo innocuo, bloccando completamente l'attacco XSS.

---

## 5. Laboratorio d'aula a 3 livelli (90 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Avvia `SmartCampusWsServer` + `SensoreSimulatore`. Apri contemporaneamente `codice/client-web/index.html` nel browser e `codice/client-swing/avvia_client_swing.bat`. Verifica che entrambi ricevano gli stessi allarmi in tempo reale. |
| **Intermedio** | Imposta il filtro `LAB-INFO-2` sulla Console Swing e `ALL` sulla Dashboard Web. Verifica che la finestra Swing visualizzi solo gli eventi di `LAB-INFO-2` mentre il browser continua a mostrarli tutti. |
| **Avanzato** | Aggiungi nella Dashboard Web (`app.js`) la **riconnessione automatica** con backoff (`setTimeout` a 3 secondi su evento `close` non volontario) e un contatore live del numero di allarmi ricevuti nella sessione. |

---

## 6. Checklist di verifica finale (T3)

- [ ] Ho collegato sia la Dashboard Web sia la Console Desktop Java Swing allo stesso server WebSocket Java.
- [ ] So spiegare cos'è l'Event Dispatch Thread (EDT) e perché uso `SwingUtilities.invokeLater(...)`.
- [ ] Gestisco la frammentazione in `java.net.http.WebSocket.Listener.onText` tramite `StringBuilder` e il flag `last`.
- [ ] Uso `textContent` e `document.createElement` nel browser per impedire attacchi XSS nei messaggi live.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Backoff (riconnessione)** | Attesa programmata (es. 3 secondi) prima di ritentare la connessione dopo una caduta di rete. |
| **Callback asincrona** | Metodo (es. `onText`, `onOpen`) invocato automaticamente dal runtime quando arriva un evento di rete. |
| **Client eterogenei** | Applicazioni scritte in tecnologie diverse (Browser JS e Desktop Java Swing) che usano lo stesso server. |
| **DOM (Document Object Model)** | Struttura ad albero dei nodi HTML manipolata da JavaScript nel browser per aggiornare la pagina. |
| **EDT (Event Dispatch Thread)** | Unico thread autorizzato in Java Swing a creare, leggere e modificare i componenti grafici. |
| **Frammentazione (`last`)** | Suddivisione di un messaggio WebSocket in più frame consecutivi; `last == true` segna il frammento finale. |
| **Interoperabilità** | Capacità di sistemi e linguaggi diversi di scambiarsi dati senza errori grazie a standard aperti (WS + JSON). |
| **Single-Thread Rule** | Regola di Swing che impone di racchiudere ogni aggiornamento GUI dentro `SwingUtilities.invokeLater(...)`. |
| **`textContent` vs `innerHTML`** | `textContent` inserisce testo letterale sicuro; `innerHTML` interpreta tag HTML ed espone ad attacchi XSS. |
| **XSS (Cross-Site Scripting)** | Vulnerabilità che consente di eseguire codice JavaScript malevolo nel browser tramite dati non sanificati. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[Oracle JDK 21 — Interface WebSocket](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/WebSocket.html)** | Primaria | Specifica ufficiale di `WebSocket.Builder`, `Listener`, `onText` e backpressure. | Esempi nativi JDK 11+ senza dipendenze esterne. | Fonte ufficiale e neutrale del JDK. | **Grado A** |
| **[Oracle Java Tutorials — The Event Dispatch Thread](https://docs.oracle.com/javase/tutorial/uiswing/concurrency/dispatch.html)** | Primaria | Spiegazione canonica della Single-Thread Rule in Java Swing. | Pattern immediato per `SwingUtilities.invokeLater`. | Documentazione didattica ufficiale Oracle. | **Grado A** |
| **[MDN Web Docs — WebSocket Client API](https://developer.mozilla.org/en-US/docs/Web/API/WebSocket)** | Primaria | Riferimento completo di eventi `open`, `message`, `close`, `error` nel browser. | Snippet moderni direttamente applicati in `codice/client-web/app.js`. | Documentazione aperta della comunità Web. | **Grado A** |
| **[OWASP Cheat Sheet — Cross Site Scripting Prevention](https://cheatsheetseries.owasp.org/cheatsheets/Cross_Site_Scripting_Prevention_Cheat_Sheet.html)** | Secondaria | Linee guida di sicurezza riconosciute a livello industriale contro XSS nel DOM. | Regole operative pratiche su `textContent` vs `innerHTML`. | Fondazione no-profit di riferimento per la sicurezza web. | **Grado A** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T3*
