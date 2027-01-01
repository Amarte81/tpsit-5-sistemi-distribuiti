# T8 — Client Java Swing con HttpClient e Integrazione Ibrida REST + WebSocket

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 3 · Web Services · **Durata:** 150 minuti  
> **Prerequisiti:** Modulo T3 (Console Swing WebSocket) e Modulo T7 (Micro-API REST PHP su XAMPP)  
> **Strumenti:** JDK 11+ (`java.net.http.HttpClient`), `gson-2.11.0.jar`, XAMPP  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Questo modulo realizza il **momento "wow" dell'intero percorso TPSIT**: unire i due mondi costruiti finora. La tua **Console Operatore Desktop Java Swing** non usa più solo WebSocket, ma interroga in tempo reale le **Micro-API REST PHP su XAMPP** usando **`java.net.http.HttpClient`** (nativo in JDK 11+, zero JAR extra oltre a Gson).

Allo stesso tempo, il **Server WebSocket Java** invia un `POST` JSON all'API PHP ogni volta che scatta un allarme, salvandolo su MySQL. Modificando una soglia da Java Swing, il database si aggiorna via PHP, il server WebSocket applica subito la nuova regola e la Dashboard Web nel browser mostra l'effetto in diretta!

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — Chiamata HTTP sincrona bloccante dentro un bottone Swing
```java
// ERRORE: client.send(...) dentro ActionListener blocca l'EDT!
btnCarica.addActionListener(e -> {
    HttpResponse<String> resp = httpClient.send(req, BodyHandlers.ofString());
    // Se XAMPP è spento o lento, tutta la finestra Swing si congela e non risponde!
});
```

### DOPO — `sendAsync(...)` + `CompletableFuture` + ritorno sicuro sull'EDT
```java
httpClient.sendAsync(req, HttpResponse.BodyHandlers.ofString())
    .thenAccept(resp -> SwingUtilities.invokeLater(() -> {
        if (resp.statusCode() != 200) {
            lblStatoRest.setText("Errore HTTP " + resp.statusCode());
            return;
        }
        RispostaLetture data = gson.fromJson(resp.body(), RispostaLetture.class);
        aggiornaTabella(data.letture);
    }))
    .exceptionally(ex -> {
        SwingUtilities.invokeLater(() -> lblStatoRest.setText("Rete non raggiungibile"));
        return null;
    });
```
- L'interfaccia Swing resta **sempre cliccabile** anche se il server impiega 4 secondi o è irraggiungibile.
- Il timeout esplicito (`.timeout(Duration.ofSeconds(5))`) evita richieste appese all'infinito.

---

## 3. Concetti chiave e metodo operativo

### 3.1 I 3 mattoni di `java.net.http.HttpClient` (JDK 11+)

| Classe JDK 11+ | Ruolo | Esempio in `SmartCampusSwingClient.java` |
| :--- | :--- | :--- |
| **`HttpClient`** | Client riutilizzabile con pool di connessioni e `connectTimeout`. | `HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4)).build()` |
| **`HttpRequest`** | Richiesta immutabile: URI, metodo (`GET`/`POST`/`PUT`), header (`Authorization`), body, `timeout`. | `.header("Authorization", "Bearer " + token).PUT(BodyPublishers.ofString(json))` |
| **`HttpResponse<String>`** | Risposta con `statusCode()`, `headers()` e `body()` JSON da passare a `Gson`. | `if (resp.statusCode() == 200) gson.fromJson(resp.body(), ...)` |

### 3.2 Il flusso completo ibrido (Swing ↔ PHP/MySQL ↔ WS Java ↔ Browser)
Segui la catena di eventi quando l'operatore cambia la soglia CO2 di `LAB-INFO-2` da `1000` a `850 ppm` nella Console Java Swing:
1. **Swing → PHP (`PUT /api/soglie.php`):** invia JSON + header `Authorization: Bearer <token>`.
2. **PHP → MySQL (`UPDATE aule`):** valida il token, aggiorna la soglia in modo persistente e risponde `200 OK`.
3. **Swing → Server WS Java (`AGGIORNA_SOGLIA`):** appena arriva `200 OK`, Swing avvisa il server WebSocket così la nuova soglia `850` entra in vigore subito in RAM senza riavviare nulla.
4. **Sensore → Server WS → PHP (`POST /api/letture.php`):** appena arriva una lettura di `920 ppm` (> `850`), scatta `ALLARME_SOGLIA`, che viene sia trasmesso in broadcast a Swing/Browser sia salvato nello storico MySQL via `sendAsync`!

### 3.3 Gestione degli errori in rete distribuita
In un sistema distribuito i guasti sono normali, mai eccezioni impreviste:
- **Errore di rete** (XAMPP spento, porta chiusa, timeout) → catturato da `.exceptionally(...)`.
- **Errore HTTP applicativo** (`401` token errato, `404` aula inesistente, `422` valore non valido, `500` errore DB) → gestito controllando `resp.statusCode()`, perché per `HttpClient` una risposta `401` è comunque una risposta HTTP valida!

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **API HTTP moderna standard nel JDK:** `java.net.http.HttpClient` (standardizzato con JEP 321 in Java 11) sostituisce il vecchio `HttpURLConnection`, supportando nativamente HTTP/2, chiamate asincrone `CompletableFuture` e WebSocket ([Oracle JDK 21 — HttpClient](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/HttpClient.html)).
- **Resilienza lato client:** combinare timeout espliciti e gestione asincrona previene il blocco dei thread applicativi e garantisce degradazione elegante in caso di servizio temporaneamente offline ([Oracle JDK 21 — CompletableFuture](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CompletableFuture.html)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **generatore parametrico** nelle slide LIM (`T8_LIM.html`).

### Livello Base
- **Traccia:** un client Java Swing invia `PUT /api/soglie.php` e riceve `HTTP 401 Unauthorized`. Perché il blocco `.exceptionally(...)` di `sendAsync()` **non** viene eseguito?
- **Indizio:** distingui tra *errore di trasporto TCP/timeout* e *risposta HTTP ricevuta con codice 4xx*.
- **Soluzione passo-passo:**
  1. Il server PHP ha risposto correttamente sul canale TCP con una risposta HTTP valida (`401`).
  2. Quindi entra in `.thenAccept(resp -> ...)` dove devi controllare `if (resp.statusCode() != 200)` e mostrare un messaggio chiaro all'operatore.

### Livello Intermedio
- **Traccia:** scrivi la costruzione di un `HttpRequest` JDK 11+ per inviare una `POST` a `http://localhost/smart-campus/api/letture.php` con timeout di 4 secondi, `Content-Type: application/json`, header `Authorization: Bearer DEMO123` e body JSON `payload`.
- **Indizio:** usa `HttpRequest.newBuilder().uri(...).timeout(...).header(...).POST(HttpRequest.BodyPublishers.ofString(payload)).build()`.
- **Soluzione passo-passo:**
  ```java
  HttpRequest req = HttpRequest.newBuilder()
      .uri(URI.create("http://localhost/smart-campus/api/letture.php"))
      .timeout(Duration.ofSeconds(4))
      .header("Content-Type", "application/json")
      .header("Authorization", "Bearer DEMO123")
      .POST(HttpRequest.BodyPublishers.ofString(payload))
      .build();
  ```

### Livello Avanzato
- **Traccia:** nella Console Swing vuoi cambiare la soglia di `LAB-INFO-2` sia su MySQL (`PUT /api/soglie.php`) sia sul Server WebSocket (`AGGIORNA_SOGLIA`). Perché devi inviare il messaggio WebSocket **solo dentro `.thenAccept` dopo aver verificato `resp.statusCode() == 200`** e non prima della `PUT`?
- **Indizio:** pensa a cosa succede se il token è sbagliato (`401`) o il DB è giù (`500`).
- **Soluzione passo-passo:**
  1. Se inviassi prima il messaggio WebSocket e la `PUT` PHP fallisse con `401` o `500`, il Server WebSocket e il Database MySQL avrebbero **soglie diverse** (stato inconsistente).
  2. Inviando `AGGIORNA_SOGLIA` solo dopo `resp.statusCode() == 200`, MySQL resta la **fonte di verità** e il real-time si allinea solo su modifiche confermate.

---

## 5. Laboratorio d'aula a 3 livelli (75 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Esegui `codice/installa_su_xampp.bat`, avvia XAMPP + `SmartCampusWsServer` (con `API_BASE_URL` attivo: all'avvio sincronizza automaticamente le soglie CO2 salvate su MySQL tramite `GET /api/aule.php`) + `SmartCampusSwingClient`. Clicca **"Aggiorna Storico (GET)"** nella scheda 2 e verifica che la `JTable` si popoli dai dati MySQL (sulla LIM senza XAMPP puoi anche usare il pulsante **"🧪 Avvia Demo Offline"** nella Dashboard Web). |
| **Intermedio** | Prova la **demo end-to-end interoperabile**: abbassa la soglia di `LAB-INFO-2` a `700 ppm` dalla Console Swing (PUT), verifica `HTTP 200 OK`, avvia il simulatore e osserva l'allarme comparire sia su Swing sia sulla Dashboard Web e nello storico MySQL! |
| **Avanzato** | Aggiungi un menu a tendina nella scheda 2 di `SmartCampusSwingClient.java` per filtrare lo storico REST per singola aula (`?aula=LAB-INFO-2`), gestendo un eventuale `401` con una finestra `JOptionPane` sull'EDT. Apri una PR sul tuo repo. |

---

## 6. Checklist di verifica finale (T8)

- [ ] Uso `java.net.http.HttpClient` con `sendAsync()`, `timeout()` e `SwingUtilities.invokeLater()`.
- [ ] Invio correttamente header `Content-Type` e `Authorization: Bearer` da Java verso PHP.
- [ ] Distinguo errori di rete (`.exceptionally`) da errori HTTP applicativi (`resp.statusCode()`).
- [ ] Ho verificato il ciclo completo interoperabile **Swing ↔ API PHP/MySQL ↔ Server WS Java ↔ Browser**.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **`CompletableFuture`** | Oggetto Java che rappresenta il risultato futuro di un'operazione asincrona (`thenAccept`, `exceptionally`). |
| **Degradazione elegante** | Comportamento controllato di un client che resta reattivo e mostra un avviso chiaro quando un server è offline. |
| **Errore HTTP applicativo** | Risposta HTTP valida ricevuta dal server con codice `4xx`/`5xx` (gestita controllando `resp.statusCode()`). |
| **Errore di trasporto (rete)** | Guasto di connessione, DNS o timeout prima della risposta HTTP (catturato dal blocco `.exceptionally(...)`). |
| **Fonte di verità (*Source of Truth*)** | Archivio autorevole dello stato (MySQL via API PHP) su cui gli altri nodi (server WS) si allineano. |
| **`HttpClient` (JDK 11+)** | Client HTTP/2 e WebSocket standard di Java (`java.net.http`) che supporta chiamate asincrone senza JAR extra. |
| **`HttpRequest` / `HttpResponse`** | Oggetti immutabili di `java.net.http` che descrivono richiesta (URI, metodo, header, body) e risposta ricevuta. |
| **Integrazione ibrida (REST + WS)** | Architettura che combina WebSocket per gli eventi live e REST/JSON per storico e configurazioni persistenti. |
| **`sendAsync()`** | Metodo non bloccante di `HttpClient` che esegue la chiamata su un thread di rete lasciando libero l'EDT Swing. |
| **Timeout** | Tempo massimo di attesa (es. 4–5 secondi) oltre il quale la richiesta fallisce evitando attese infinite. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[Oracle JDK 21 — Package java.net.http](https://docs.oracle.com/en/java/javase/21/docs/api/java.net.http/java/net/http/package-summary.html)** | Primaria | Documentazione ufficiale di `HttpClient`, `HttpRequest`, `HttpResponse` e `sendAsync`. | Esempi compatibili con JDK 11/17/21 senza librerie esterne. | Fonte primaria del linguaggio Java. | **Grado A** |
| **[OpenJDK JEP 321 — Standard HTTP Client](https://openjdk.org/jeps/321)** | Primaria | Specifica progettuale dell'API HTTP moderna e asincrona in Java. | Chiarisce motivazioni architetturali rispetto a `HttpURLConnection`. | Specifica aperta OpenJDK. | **Grado A** |
| **[Oracle Java Tutorials — Worker Threads and SwingWorker / EDT](https://docs.oracle.com/javase/tutorial/uiswing/concurrency/index.html)** | Primaria | Linee guida ufficiali per mantenere reattive le applicazioni Swing durante I/O. | Direttamente applicato in `SmartCampusSwingClient.java`. | Documentazione didattica ufficiale. | **Grado A** |
| **[MDN Web Docs — Using the Fetch API](https://developer.mozilla.org/en-US/docs/Web/API/Fetch_API/Using_Fetch)** | Primaria | Riferimento parallelo lato browser per `fetch()` `GET`/`PUT` con header `Authorization`. | Consente il confronto simmetrico tra client Java Swing e client Web JS. | Documentazione aperta della comunità Web. | **Grado A** |
| **[Tanenbaum & Van Steen — Distributed Systems (4th ed., Cap. 4 Communication)](https://www.distributed-systems.net/)** | Secondaria | Modello teorico della comunicazione sincrona vs asincrona nei sistemi distribuiti. | Aiuta a motivare scelte di resilienza e timeout al Colloquio d'Esame. | Manuale universitario gratuito triangolato con OpenJDK JEP 321. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T8*
