# T10 — Uso Critico dell'IA nel Coding: Caccia alle Allucinazioni, Test e Sicurezza

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** SPINA DORSALE · **Unità / Incontro:** UDA 4 · IA Critica · **Durata:** 180 minuti  
> **Prerequisiti:** Modulo T5 (Git/PR) e Modulo T8 (Stack REST + WebSocket Smart Campus)  
> **Strumenti:** VS Code, Git, `curl`, `codice/ai-audit-sfida/`, assistente IA opzionale  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Nel mondo del lavoro moderno gli assistenti basati su **LLM (Large Language Models)** aiutano a scrivere test, documentazione e bozze di codice. Tuttavia, un LLM genera codice statisticamente plausibile, **non verificato**: se lo copi senza controllo, introduci vulnerabilità di sicurezza, bug di concorrenza o segreti esposti.

In questo modulo impari a trasformarti da "utente che copia" a **revisore critico**: individui i 5 difetti tipici dell'IA nei sistemi distribuiti (usando `codice/ai-audit-sfida/`), usi l'IA per generare **smoke test negativi** verificati a mano e documenti le tue scelte nel diario **`AI_REVIEW_LOG.md`** in piena coerenza con la responsabilità richiesta al Colloquio d'Esame.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — Prompt vago e copia-incolla cieco (`codice/ai-audit-sfida/`)
```text
Prompt ingenuo: "Scrivimi un endpoint PHP per leggere le letture di un'aula e un metodo Java Swing per mostrarle"
```
Risultato tipico dell'IA non vincolata:
- **PHP:** `Access-Control-Allow-Origin: *`, HTTP `200` anche sugli errori e **SQL Injection** via concatenazione (`WHERE codice_aula = '" . $aula . "'`).
- **Java Swing:** token segreto scritto in chiaro nella classe (`SECRET_API_TOKEN = "..."`), nessun timeout HTTP, nessun controllo su `resp.statusCode()` / `null`, e modifica di `JLabel` **fuori dall'Event Dispatch Thread**!

### DOPO — Prompting vincolato + Code Review in 5 punti + Verifica reale
```text
Prompt ingegneristico:
"Contesto: Smart Campus PHP 8+ PDO + Java 11 Swing.
Vincoli: usa solo Prepared Statements PDO, token da config.php (mai hardcoded),
CORS ristretto a http://localhost, status 400/401/404/422, SwingUtilities.invokeLater()
e timeout 4s su HttpClient. Restituisci anche 3 casi di test negativi con curl."
```
- Ogni riga ricevuta viene **letta, compilata (`javac`/`php -l`) e testata con casi negativi** prima di entrare in un commit Git.

---

## 3. Concetti chiave e metodo operativo

### 3.1 Tassonomia dei 5 bug tipici dell'IA nei sistemi distribuiti

| # | Bug generato spesso da un LLM | Rischio concreto | Come si individua e si corregge |
| :-: | :--- | :--- | :--- |
| **1** | **`Access-Control-Allow-Origin: *`** | Qualsiasi sito malevolo può leggere risposte dal browser dell'utente. | Restringi all'origine configurata in `config.php` (`sc_setup_headers()`). |
| **2** | **HTTP `200 OK` su errore** | Client Java e JS pensano che la richiesta sia riuscita e vanno in crash sul parsing. | Usa codici semantici (`400`, `401`, `404`, `422`, `500`). |
| **3** | **SQL Injection** (concatenazione stringhe) | Un attaccante legge o cancella l'intero database passando `' OR 1=1 --`. | Usa sempre **PDO Prepared Statements** (`prepare` + `execute`). |
| **4** | **Segreti hardcoded nel codice** | Chiunque cloni il repo su GitHub ruba token e password DB. | Usa `config.php` / `.env` esclusi da `.gitignore` (o `System.getenv()`). |
| **5** | **Violazione EDT Swing + assenza timeout/`null` check** | Finestra congelata, glitch grafici, `NullPointerException` su JSON di errore. | Wrappa sempre la GUI in `SwingUtilities.invokeLater()`, imposta `.timeout()` e controlla `statusCode()`. |

### 3.2 La regola aurea aziendale e d'Esame: Paternità del Codice
- **Responsabilità:** quando esegui `git commit`, il nome nell'autore del commit è **il tuo**, non quello dell'IA.
- **Privacy nei prompt:** non incollare mai password reali, chiavi API, dati personali di studenti o database reali dentro una chat IA.
- **Uso ad alto valore dell'IA:** eccellente per generare **test negativi (`smoke_test.ps1`)**, spiegare uno stack trace di errore, proporre casi limite (stringa vuota, valore negativo, server offline) e controllare l'ortografia di `README.md` / `API.md`.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Vulnerabilità nel codice generato da IA:** studi peer-reviewed (IEEE Symposium on Security and Privacy) mostrano che una quota rilevante di snippet generati da modelli LLM senza revisione contiene vulnerabilità note come SQL Injection e credenziali hardcoded ([Pearce et al., IEEE S&P — Asleep at the Keyboard?](https://arxiv.org/abs/2108.09293)).
- **Sicurezza specifica per LLM:** la guida OWASP individua rischi legati all'affidamento acritico (*Overreliance*) e alla fuga di segreti nei prompt ([OWASP Top 10 for LLM Applications](https://owasp.org/www-project-top-10-for-large-language-model-applications/)).
- **Quadro normativo scolastico ed europeo:** l'AI Act europeo e le linee guida scolastiche sottolineano la supervisione umana (*human-in-the-loop*) e la trasparenza d'uso ([Regolamento UE 2024/1689 — AI Act](https://eur-lex.europa.eu/eli/reg/2024/1689/oj)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **widget Audit IA** e il **generatore parametrico** nelle slide LIM (`T10_LIM.html`).

### Livello Base
- **Traccia:** un assistente IA propone `private static final String TOKEN = "SC-PROD-991";` in una classe Java destinata a GitHub. Quale difetto di sicurezza rappresenta e come va corretto?
- **Indizio:** pensa a cosa succede appena fai `git push` su un repository pubblico.
- **Soluzione passo-passo:**
  1. È un **segreto hardcoded** (CWE-798): rimane visibile nella cronologia Git anche se poi cancelli la riga.
  2. Leggi il token da variabile d'ambiente (`System.getenv("API_TOKEN")`) o da file locale escluso in `.gitignore`.

### Livello Intermedio
- **Traccia:** l'IA scrive in PHP `$sql = "SELECT * FROM aule WHERE codice = '$codice'";`. Mostra quale input malevolo rompe la query e scrivi la versione corretta con PDO Prepared Statement.
- **Indizio:** usa un segnaposto `:codice` con `$pdo->prepare(...)`.
- **Soluzione passo-passo:**
  1. Input malevolo: `' OR '1'='1` restituisce tutte le righe della tabella (SQL Injection).
  2. Correzione PDO:
     ```php
     $stmt = $pdo->prepare('SELECT codice, nome, soglia_co2 FROM aule WHERE codice = :codice');
     $stmt->execute([':codice' => $codice]);
     ```

### Livello Avanzato
- **Traccia:** nell'endpoint PHP buggato, l'IA ha messo `http_response_code(200)` quando manca `?aula=`, mentre in Java Swing non ha controllato `resp.statusCode()`. Spiega l'effetto a catena tra i due difetti e progetta i 2 test `curl` negativi per bloccarli in futuro.
- **Indizio:** guarda cosa accade a `gson.fromJson(resp.body(), ...)` quando arriva `{"errore":"..."}` invece dei campi dell'aula.
- **Soluzione passo-passo:**
  1. PHP risponde `200` con `{"errore":"..."}`; Java crede che la chiamata sia riuscita, crea un DTO con `dto.codice == null` e stampa `"Aula null — soglia: 0"` (bug silenzioso!).
  2. Correzione: PHP deve rispondere **`400 Bad Request`**, Java deve controllare `if (resp.statusCode() != 200)` e gestire `dto == null`.
  3. Test negativi `curl`: (a) `GET /api/endpoint_audit_buggy.php?aula=` (dopo la patch) → atteso `400`; (b) `GET /api/aule.php?codice=NON-ESISTE` → atteso `404`.

---

## 5. Laboratorio d'aula a 3 livelli (100 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Apri `codice/ai-audit-sfida/endpoint_audit_buggy.php` e `ModuloAuditBuggy.java`. Su un branch Git `fix/ai-audit`, individua tutti i **5 bug** e compila la tabella 1 in `AI_REVIEW_LOG.md`. |
| **Intermedio** | Correggi tutti e 5 i bug nei due file, verifica `php -l` e `javac`, esegui `codice/tests/smoke_test.ps1` e apri una Pull Request `fix/ai-audit` descrivendo ogni patch. |
| **Avanzato** | Aggiungi almeno **2 nuovi test negativi** a `smoke_test.ps1` (es. JSON malformato → `400`, metodo `DELETE` → `405`) e completa le sezioni 2 e 3 di `AI_REVIEW_LOG.md` documentando **un suggerimento IA accettato e uno rifiutato/corretto**. |

---

## 6. Checklist di verifica finale (T10)

- [ ] So individuare i 5 bug tipici del codice generato da IA (CORS `*`, status `200`, SQLi, segreti hardcoded, violazione EDT).
- [ ] Applico sempre la regola della **paternità del codice**: compilo e testo ogni suggerimento prima del commit.
- [ ] Non inserisco mai password, token reali o dati personali dentro un prompt IA.
- [ ] Ho compilato `AI_REVIEW_LOG.md` con una decisione motivata su cosa accettare e cosa correggere.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **AI Act (Reg. UE 2024/1689)** | Regolamento europeo sull'Intelligenza Artificiale che richiama trasparenza, gestione rischi e supervisione umana. |
| **Allucinazione (LLM)** | Codice, API o comportamento inventato o difettoso generato da un modello IA in modo statisticamente plausibile. |
| **CWE (Common Weakness Enumeration)** | Catalogo standard internazionale delle debolezze software note (es. `CWE-798` credenziali hardcoded). |
| **Human-in-the-loop** | Principio per cui un revisore umano verifica, testa e approva sempre l'output dell'IA prima dell'uso reale. |
| **LLM (Large Language Model)** | Modello linguistico generativo addestrato su grandi volumi di testo e codice, privo di verifica deterministica autonoma. |
| **Overreliance** | Affidamento acritico sui suggerimenti dell'IA che porta a introdurre bug silenziosi o falle di sicurezza. |
| **Paternità del codice** | Responsabilità tecnica e legale dello sviluppatore su ogni riga committata, anche se proposta da un assistente IA. |
| **Prompting vincolato** | Tecnica di richiesta all'IA che specifica contesto, standard di sicurezza, gestione errori e casi di test negativi. |
| **Segreto hardcoded** | Password, API key o token scritto in chiaro nel sorgente e quindi esposto a chiunque legga il repository Git. |
| **SQL Injection (SQLi)** | Vulnerabilità nata dalla concatenazione di input utente nella query SQL, prevenuta tramite PDO Prepared Statements. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[OWASP — Top 10 for Large Language Model Applications](https://owasp.org/www-project-top-10-for-large-language-model-applications/)** | Primaria | Standard industriale dei rischi di sicurezza e *Overreliance* nell'uso di LLM. | Traduce i rischi IA in checklist operative di code review. | Fondazione no-profit autorevole a livello mondiale. | **Grado A** |
| **[Regolamento (UE) 2024/1689 — Artificial Intelligence Act](https://eur-lex.europa.eu/eli/reg/2024/1689/oj)** | Primaria | Quadro normativo europeo ufficiale su trasparenza e supervisione umana (*human-in-the-loop*). | Ponte diretto con Educazione Civica e responsabilità professionale. | Fonte giuridica ufficiale dell'Unione Europea. | **Grado A** |
| **[MITRE CWE-798 — Use of Hard-coded Credentials](https://cwe.mitre.org/data/definitions/798.html)** | Primaria | Classificazione ufficiale della vulnerabilità da segreti hardcoded nel sorgente. | Chiarisce impatti reali e contromisure tramite variabili ambiente. | Catalogo standard di sicurezza software no-profit. | **Grado A** |
| **[Pearce et al. (IEEE S&P 2022) — Asleep at the Keyboard? Assessing the Security of GitHub Copilot's Code Contributions](https://arxiv.org/abs/2108.09293)** | Secondaria | Studio empirico peer-reviewed sulla frequenza di vulnerabilità CWE nel codice generato da LLM. | Dimostra con dati reali perché la code review umana resta indispensabile. | Ricerca accademica sottoposta a revisione paritaria IEEE. | **Grado A** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T10*
