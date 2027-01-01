# T5 — Git & GitHub Workflow: .gitignore, Branch, Pull Request e Conflitti

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** OBBLIGATORIO · **Unità / Incontro:** UDA 2 · Workflow · **Durata:** 180 minuti  
> **Prerequisiti:** Moduli T1–T3 (codice Smart Campus WebSocket pronto)  
> **Strumenti:** Git CLI, VS Code, account GitHub personale  
> **Versione:** v1 — Dispensa Easy-to-Read con casi pratici e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Nel mondo del lavoro **nessun team scambia codice su chiavetta USB** o cartelle chiamate `progetto_finale_v2_VERO`. Il controllo versione distribuito con **Git** e la collaborazione su **GitHub** sono il primo requisito tecnico chiesto a uno sviluppatore junior, oltre a essere la base del tuo **Capolavoro dello Studente** per l'Esame di Stato.

In questo modulo impari il flusso di lavoro professionale su un progetto reale (**Smart Campus**): proteggere i file segreti con **`.gitignore`**, scrivere **Conventional Commits**, lavorare su **feature branch**, aprire **Pull Request** documentate in Markdown e risolvere un **merge conflict** in VS Code senza panico.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — Lavoro diretto su `main` con file sporchi e segreti esposti
```bash
git add .
git commit -m "modifiche varie"
git push origin main --force
```
- Sul repository finiscono file compilati (`*.class`), cartelle dell'IDE (`.idea/`) e soprattutto **password o token (`config.php`, `.env`)** visibili pubblicamente.
- Un commit chiamato `"modifiche varie"` non spiega cosa è cambiato né permette di annullare un bug in sicurezza.
- `push --force` su `main` può cancellare il lavoro dei compagni di team.

### DOPO — Feature Branch, `.gitignore` rigoroso e Pull Request revisionata
```bash
git checkout -b feat/filtro-aule
git add SmartCampusWsServer.java
git commit -m "feat(ws): aggiungi filtro per aula su comando ISCRIVI"
git push -u origin feat/filtro-aule
# Su GitHub: apri una Pull Request -> revisione del compagno -> Merge su main!
```
- Il branch **`main`** rimane sempre stabile, compilabile e pronto per la demo.
- Ogni nuova funzionalità ha una storia pulita, descritta in Markdown e verificata prima del merge.

---

## 3. Concetti chiave e metodo operativo

### 3.1 Le 4 aree di Git e il `.gitignore` sicuro
1. **Working Directory:** i file che modifichi sul disco.
2. **Staging Area (`git add`):** l'elenco preciso delle modifiche pronte per il prossimo salvataggio.
3. **Repository Locale (`git commit`):** la fotografia permanente salvata nella cronologia `.git`.
4. **Repository Remoto (`git push` / `git pull`):** la copia condivisa su GitHub.

| Regola `.gitignore` | Che cosa esclude | Perché è obbligatoria |
| :--- | :--- | :--- |
| `*.class` / `out/` | File compilati Java | Sono rigenerabili con `javac` e creano conflitti inutili. |
| `.env` e `config.php` | Password DB e API Token | **Sicurezza critica:** un segreto su GitHub pubblico va considerato compromesso subito. |
| `.idea/` e `.vscode/` | Impostazioni locali dell'IDE | Dipendono dal singolo PC e sporcano i diff delle Pull Request. |
| `!codice/ws-java/lib/gson-2.11.0.jar` | Eccezione mirata su `*.jar` | Consente di tracciare solo la libreria didattica approvata. |

### 3.2 Conventional Commits e GitHub Flow
Usa prefissi brevi e standard nei messaggi di commit:
- **`feat:`** nuova funzionalità (es. `feat(swing): aggiungi filtro aula live`).
- **`fix:`** correzione di un bug (es. `fix(ws): gestisci JSON null senza crash`).
- **`docs:`** aggiornamento documentazione (es. `docs: aggiungi tabella endpoint in API.md`).
- **`refactor:`** miglioramento interno del codice senza cambiare il comportamento.

**Il ciclo GitHub Flow in 5 passi:**
1. Aggiorna `main` (`git checkout main && git pull`).
2. Crea un branch tematico (`git checkout -b feat/nome-breve`).
3. Fai commit piccoli e parlanti mentre lavori.
4. Pubblica il branch (`git push -u origin feat/nome-breve`) e apri una **Pull Request** con checklist Markdown.
5. Chiedi al compagno una **Code Review**, risolvi eventuali commenti o conflitti ed esegui il **Merge**.

### 3.3 Anatomia e risoluzione di un Merge Conflict
Un conflitto nasce **solo** quando due branch modificano le stesse righe dello stesso file. Git non perde nulla: inserisce tre marcatori chiari:
```text
<<<<<<< HEAD (versione del tuo branch)
soglieCo2.put("LAB-INFO-2", 950.0);
=======
soglieCo2.put("LAB-INFO-2", 1000.0);
>>>>>>> feat/aggiorna-soglie
```
Per risolverlo: scegli la riga giusta (o combina entrambe) usando l'editor **Merge Editor di VS Code**, rimuovi i marcatori `<<< === >>>`, verifica che il codice compili, poi esegui `git add <file>` e `git commit`. Nelle slide LIM (`T5_LIM.html`) trovi anche un **simulatore interattivo di risoluzione conflitti e Conventional Commits** per esercitarti prima del laboratorio.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Standard industriale universale:** la documentazione ufficiale Git e la specifica Conventional Commits garantiscono cronologie leggibili, rollback rapidi e integrazione diretta con le pipeline CI ([Pro Git Book — Chacon & Straub](https://git-scm.com/book/en/v2) · [Conventional Commits 1.0.0](https://www.conventionalcommits.org/en/v1.0.0/)).
- **Riduzione dei difetti con Code Review:** il flusso basato su Pull Request (GitHub Flow) consente di intercettare errori logici e segreti esposti prima che entrino nel ramo principale ([GitHub Docs — GitHub Flow](https://docs.github.com/en/get-started/using-github/github-flow)).

---

## 4. Casi pratici guidati per difficoltà

### Livello Base — Proteggere un segreto prima del commit
- **Scenario:** hai creato `codice/api-php/config.php` con la password del database e stai per fare `git add .`. Come verifichi che Git lo ignori davvero?
- **Indizio:** controlla lo stato dei file tracciati prima del commit.
- **Soluzione passo-passo:**
  1. Assicurati che `codice/api-php/config.php` sia presente nel file `.gitignore`.
  2. Esegui `git status`: `config.php` **non deve comparire** tra gli *Untracked files*.
  3. Puoi confermare con `git check-ignore -v codice/api-php/config.php`.

### Livello Intermedio — Riscrivere 3 commit confusi in Conventional Commits
- **Scenario:** sostituisci i messaggi `"roba"`, `"sistemato"`, `"aggiornato readme"` relativi a (1) nuova dashboard HTML, (2) correzione bug EDT Swing, (3) documentazione JSON.
- **Soluzione passo-passo:**
  1. `feat(web): crea dashboard live con connessione WebSocket`
  2. `fix(swing): sposta aggiornamento JLabel dentro SwingUtilities.invokeLater`
  3. `docs: documenta contratto JSON+Markdown nel README.md`

### Livello Avanzato — Risolvere un conflitto senza perdere dati
- **Scenario:** il compagno A su `main` cambia la soglia di `LAB-INFO-1` a `950` e aggiunge `LAB-RETI`; il compagno B su `feat/soglie` cambia `LAB-INFO-2` a `900` sulla riga adiacente. Come risolvi il conflitto dopo `git merge main`?
- **Soluzione passo-passo:**
  1. Apri il file segnalato da `git status` (`both modified`) in VS Code.
  2. Mantieni **entrambe** le modifiche valide (sia `LAB-INFO-1 = 950` + `LAB-RETI`, sia `LAB-INFO-2 = 900`), eliminando tutti i marcatori `<<<<<<<`, `=======`, `>>>>>>>`.
  3. Compila con `javac` per verificare che la sintassi sia intatta, poi chiudi con `git add` e `git commit`.

---

## 5. Laboratorio d'aula a 3 livelli (110 minuti)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Crea il tuo repository personale `smart-campus-tpsit` su GitHub, aggiungi `.gitignore`, importa il codice di UDA 1 e scrivi un `README.md` in Markdown con architettura e tabella dei campi JSON. |
| **Intermedio** | Lavora in coppia (owner + collaborator): ciascuno apre un branch (`feat/docs-json`, `feat/filtro-aula`), fa 2 Conventional Commits, apre una **Pull Request** e recensisce la PR del compagno prima del merge. |
| **Avanzato** | Genera intenzionalmente un **merge conflict** modificando in due la stessa riga di soglia nel `README.md` o in `SmartCampusWsServer.java`, risolvilo nel Merge Editor di VS Code e completa il merge pulito su `main`. |

---

## 6. Checklist di verifica finale (T5)

- [ ] Ho configurato un `.gitignore` che protegge `*.class`, `.env`, `config.php` e cartelle IDE.
- [ ] Scrivo commit chiari seguendo la convenzione `feat:`, `fix:`, `docs:`, `refactor:`.
- [ ] So creare un feature branch, aprire una Pull Request in Markdown e fare review a un compagno.
- [ ] So risolvere un merge conflict in VS Code verificando che il codice compili prima del commit finale.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **Branch** | Ramo isolato della cronologia Git dove sviluppi una funzionalità (`feat/...`) o correzione (`fix/...`) senza toccare `main`. |
| **Code Review** | Revisione del codice effettuata da un compagno o collega dentro una Pull Request prima del merge. |
| **Commit atomico** | Salvataggio Git piccolo e coerente che racchiude una sola modifica logica verificata e compilabile. |
| **Conventional Commits** | Convenzione per i messaggi di commit con prefisso standard (`feat:`, `fix:`, `docs:`, `refactor:`). |
| **GitHub Flow** | Flusso collaborativo in 5 passi basato su ramo `main` sempre stabile, feature branch, Pull Request e merge. |
| **`.gitignore`** | File di configurazione che impedisce a Git di tracciare binari (`*.class`), cartelle IDE e segreti (`.env`, `config.php`). |
| **Merge Conflict** | Sovrapposizione segnalata da Git (`<<<<<<<`, `=======`, `>>>>>>>`) quando due branch modificano le stesse righe. |
| **Pull Request (PR)** | Richiesta formale su GitHub per integrare un branch in `main` dopo discussione, review e controlli CI. |
| **Staging Area (`git add`)** | Area intermedia di Git in cui selezioni con precisione i file pronti per entrare nel prossimo commit. |
| **Working Directory** | Cartella locale sul disco contenente i file correnti del progetto che modifichi nell'editor. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[Git Documentation — Pro Git Book (2nd ed.)](https://git-scm.com/book/en/v2)** | Primaria | Manuale ufficiale open-source su commit, branch, merge e risoluzione conflitti. | Esempi CLI completi e immediatamente eseguibili in laboratorio. | Fonte ufficiale e gratuita del progetto Git. | **Grado A** |
| **[GitHub Docs — GitHub Flow & Pull Requests](https://docs.github.com/en/get-started/using-github/github-flow)** | Primaria | Guida ufficiale al modello collaborativo basato su branch e Pull Request. | Procedura passo-passo coerente con il workflow aziendale reale. | Documentazione ufficiale della piattaforma usata in classe. | **Grado A** |
| **[Conventional Commits 1.0.0 Specification](https://www.conventionalcommits.org/en/v1.0.0/)** | Primaria | Specifica leggera e condivisa a livello industriale per i messaggi di commit. | Facilita changelog, review e valutazione della cronologia di progetto. | Standard aperto community-driven. | **Grado A** |
| **[MIT — The Missing Semester of Your CS Education (Version Control)](https://missing.csail.mit.edu/2020/version-control/)** | Secondaria | Spiegazione rigorosa del modello a grafo (DAG) di Git e buone pratiche. | Chiarisce il "perché" dei comandi evitando l'uso meccanico a memoria. | Corso universitario aperto del MIT triangolato con Pro Git. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T5*
