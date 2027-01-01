# T11 — Container (Docker/Compose), CI/CD GitHub Actions e Cloud in Produzione

> **Autore:** Prof. Marco R. Cristaldi · **Realizzato con:** Intelligenza Artificiale Google Gemini  
> **Ruolo nel corso:** AVANZATO / EXTRA · **Unità / Incontro:** UDA 5 · DevOps & Cloud · **Durata:** 180 minuti  
> **Prerequisiti:** Modulo T5 (GitHub Flow) e Modulo T8 (Stack multi-servizio Smart Campus)  
> **Strumenti:** VS Code, GitHub Actions (`.github/workflows/ci.yml`), `codice/docker/`, LIM (demo docente)  
> **Versione:** v1 — Dispensa Easy-to-Read con esempi graduati e Tabella Fonti KSM

---

## 1. Perché questo argomento serve

Sul tuo PC scolastico Smart Campus funziona perché hai avviato manualmente XAMPP, importato `smart_campus.sql` e lanciato Java con JDK 21. Ma quando consegni il software a un'azienda o lo pubblichi sul Cloud nasce il classico problema: **"Sul mio PC funziona, sul server no!"**.

In questo modulo completi la visione ingegneristica **dal codice alla produzione** senza dover installare Docker sui PC scolastici: confronti **Container e Virtual Machine**, impari a leggere e scrivere `Dockerfile` e `docker-compose.yml`, analizzi una vera pipeline **CI/CD con GitHub Actions** (già attiva su questo repository!) e colleghi il deploy Cloud (**IaaS / PaaS / SaaS** e **Reverse Proxy HTTPS/WSS**) a Sistemi e Reti.

Questa dispensa usa criteri **Easy-to-Read**: frasi brevi, forma attiva, zero doppie negazioni e parole chiave in grassetto.

---

## 2. Confronto pratico: PRIMA e DOPO

### PRIMA — Deploy manuale e verifiche "a memoria"
- Ogni membro del team installa versioni diverse di PHP, MySQL e JDK sul proprio computer.
- Le istruzioni di installazione sono 20 passi manuali in un documento obsoleto.
- Gli errori di sintassi o compilazione si scoprono solo il giorno della consegna o della demo in aula.

### DOPO — Container dichiarativi (`docker-compose.yml`) + CI automatica (`ci.yml`)
- **Immagini e Container:** `Dockerfile.api-php` e `Dockerfile.ws-java` impacchettano codice + runtime esatto (PHP 8.3 + Apache, JDK 21 Temurin).
- **Orchestrazione locale/demo:** un singolo file `codice/docker/docker-compose.yml` avvia **3 servizi isolati** (`db`, `api-php`, `ws-java`) connessi su una rete virtuale privata (`smart_campus_net`).
- **Continuous Integration (`.github/workflows/ci.yml`):** a ogni `git push` o Pull Request su GitHub, un runner cloud automatico esegue `php -l`, valida i JSON, compila Java (`javac`) e lancia il test end-to-end `WsEndToEndTest`!

---

## 3. Concetti chiave e metodo operativo

### 3.1 Virtual Machine vs Container (confronto d'Esame)

| Caratteristica | Virtual Machine (VM) | Container (Docker) |
| :--- | :--- | :--- |
| **Livello di isolamento** | Emula hardware completo tramite **Hypervisor** | Isola processi applicativi condividendo il **kernel** del sistema host |
| **Sistema Operativo** | Ogni VM include un **intero OS guest** (diversi GB) | Nessun OS duplicato: solo binari e librerie dell'app (decine/centinaia di MB) |
| **Tempo di avvio** | Decine di secondi o minuti | **Millisecondi o pochi secondi** |
| **Uso tipico** | Isolamento forte tra OS diversi (es. Windows su host Linux) | Microservizi, ambienti riproducibili, deploy Cloud e CI/CD |

### 3.2 Anatomia di `Dockerfile` e `docker-compose.yml` (`codice/docker/`)
- **`Dockerfile` (ricetta dell'immagine):**
  - `FROM eclipse-temurin:21-jdk-alpine` → immagine base minimale con JDK 21.
  - `WORKDIR /app` → cartella di lavoro interna al container.
  - `COPY ...` → copia sorgenti Java e `gson-2.11.0.jar`.
  - `RUN javac ...` → compila durante la costruzione dell'immagine (*build time*).
  - `EXPOSE 8081` → documenta la porta esposta dal servizio.
  - `CMD ["java", ...]` → comando avviato quando nasce il container (*run time*).
- **`docker-compose.yml` (orchestra dei 3 servizi):**
  - **Rete interna `smart_campus_net`:** i container si chiamano per **nome servizio** (`DB_HOST: db`, `API_BASE_URL: http://api-php/api`) invece di usare `localhost`!
  - **Volumi (`sc_mysql_data`):** i container sono effimeri; il volume conserva i dati MySQL anche se il container `db` viene riavviato o ricreato.
  - **Segreti fuori dal file:** password e token arrivano da `${DB_PASS}` e `${API_TOKEN}` tramite file `.env` escluso da Git.

### 3.3 CI/CD, Modelli Cloud (IaaS / PaaS / SaaS) e Reverse Proxy HTTPS/WSS
- **CI (Continuous Integration):** controlli automatici su ogni commit/PR (lint, build, test) → file `.github/workflows/ci.yml`.
- **CD (Continuous Delivery/Deployment):** rilascio automatico dell'applicazione testata verso l'ambiente di staging o produzione.
- **Modelli di servizio Cloud (ponte con Sistemi e Reti):**
  - **IaaS** (*Infrastructure as a Service*): noleggi VM, reti e dischi virtuali (gestisci tu OS e runtime).
  - **PaaS** (*Platform as a Service*): carichi il codice o il container; il provider gestisce OS, scaling e certificati HTTPS.
  - **SaaS** (*Software as a Service*): applicazione finita via browser (es. GitHub, Gmail, Google Workspace).
- **Reverse Proxy in produzione (Nginx / Caddy):** sta davanti ai container, espone solo la porta **443**, gestisce il certificato **TLS** (terminazione **HTTPS** e **WSS**) e inoltra `/api/*` al container `api-php` e `/ws` al container `ws-java`.

### 📊 Perché questo metodo funziona (Evidenze e riferimenti)
- **Standard de facto di impacchettamento:** la documentazione ufficiale Docker e la specifica Compose definiscono sintassi portabile tra ambiente di sviluppo e piattaforme Cloud ([Docker Docs — Dockerfile Reference](https://docs.docker.com/reference/dockerfile/) · [Compose Specification](https://docs.docker.com/reference/compose-file/)).
- **Automazione CI/CD e tassonomia Cloud:** GitHub Actions esegue pipeline dichiarative YAML a ogni Pull Request, mentre il NIST definisce in modo univoco IaaS, PaaS e SaaS per i programmi di Sistemi e Reti / TPSIT ([GitHub Docs — Understanding GitHub Actions](https://docs.github.com/en/actions/about-github-actions/understanding-github-actions) · [NIST SP 800-145 — The NIST Definition of Cloud Computing](https://csrc.nist.gov/pubs/sp/800/145/final)).

---

## 4. Esempi ed esercizi graduati per difficoltà

> Questi esempi alimentano anche il **generatore parametrico** nelle slide LIM (`T11_LIM.html`).

### Livello Base
- **Traccia:** dentro `docker-compose.yml`, il servizio `api-php` deve connettersi al database nel servizio `db`. Perché nell'ambiente Compose imposti `DB_HOST: db` e **non** `DB_HOST: 127.0.0.1`?
- **Indizio:** ogni container ha la propria interfaccia di loopback isolata.
- **Soluzione passo-passo:**
  1. Dentro il container `api-php`, `127.0.0.1` (`localhost`) indica il container `api-php` stesso, dove MySQL non gira!
  2. La rete bridge di Docker fornisce un DNS interno che risolve il nome del servizio **`db`** all'IP del container MySQL.

### Livello Intermedio
- **Traccia:** nel `docker-compose.yml` di Smart Campus vedi `ports: - "8080:80"` sul servizio `api-php`. Quale porta usa il tuo browser sul PC host e quale porta ascolta Apache dentro il container?
- **Indizio:** la sintassi di Docker è sempre `PORTA_HOST:PORTA_CONTAINER`.
- **Soluzione passo-passo:**
  1. A sinistra dei due punti (`8080`): porta esposta sul **PC host** (`http://localhost:8080/api/aule.php`).
  2. A destra dei due punti (`80`): porta interna su cui ascolta **Apache dentro il container**.

### Livello Avanzato
- **Traccia:** il container `db` viene eliminato e ricreato con `docker compose down && docker compose up`. Cosa succede ai dati della tabella `letture` se è montato il volume nominato `sc_mysql_data:/var/lib/mysql`, rispetto al caso senza volume?
- **Indizio:** distingui tra filesystem effimero del container e volume persistente gestito da Docker.
- **Soluzione passo-passo:**
  1. **Senza volume:** alla distruzione del container, tutti i dati salvati in `/var/lib/mysql` vengono persi definitivamente.
  2. **Con volume nominato `sc_mysql_data`:** i dati sopravvivono al riavvio e alla ricreazione del container `db` (vengono eliminati solo con `docker compose down -v`).

---

## 5. Laboratorio d'aula a 3 livelli (80 minuti · Taglio concettuale in VS Code + Demo docente)

| Livello | Attività operativa in classe o laboratorio |
| :--- | :--- |
| **Base** | Apri in VS Code `codice/docker/Dockerfile.ws-java`, `Dockerfile.api-php` e `docker-compose.yml`: annota a margine il ruolo di ogni istruzione (`FROM`, `COPY`, `RUN`, `CMD`, `ports`, `volumes`, `networks`). |
| **Intermedio** | Copia `.github/workflows/ci.yml` nel tuo repository GitHub `smart-campus-tpsit`, apri una Pull Request e verifica dal tab **Actions** su GitHub la spunta verde automatica su PHP lint, compilazione Java e `WsEndToEndTest`! |
| **Avanzato** | Estendi concettualmente `docker-compose.yml` aggiungendo un 4° servizio `proxy` basato su `nginx:alpine` che espone la porta `443` e inoltra `/api/` a `api-php:80` e `/ws` a `ws-java:8081` (schema testuale + file `nginx.conf` didattico). |

---

## 6. Checklist di verifica finale (T11)

- [ ] So confrontare **Virtual Machine** e **Container** su kernel, peso e velocità di avvio.
- [ ] Leggo e completo un `Dockerfile` (`FROM`, `WORKDIR`, `COPY`, `RUN`, `EXPOSE`, `CMD`) e un `docker-compose.yml` a più servizi.
- [ ] Capisco perché tra container si usa il nome servizio (`db`, `api-php`) e perché i database richiedono volumi persistenti.
- [ ] So spiegare una pipeline **CI/CD** (GitHub Actions), i modelli **IaaS/PaaS/SaaS** e il ruolo del **Reverse Proxy HTTPS/WSS**.

---

## 7. Glossario dei termini tecnici

| Termine | Significato operativo |
| :--- | :--- |
| **CI / CD** | *Continuous Integration* (test automatici a ogni push/PR) e *Continuous Delivery/Deployment* (rilascio automatizzato). |
| **Container** | Processo applicativo isolato che impacchetta codice e dipendenze condividendo il kernel del sistema host. |
| **`Dockerfile`** | File dichiarativo con le istruzioni (`FROM`, `COPY`, `RUN`, `CMD`) per costruire un'immagine Docker riproducibile. |
| **`docker-compose.yml`** | Manifest YAML che definisce, collega su rete privata e avvia più container coordinati (`db`, `api-php`, `ws-java`). |
| **GitHub Actions** | Piattaforma CI/CD integrata in GitHub che esegue workflow YAML su runner cloud a ogni `push` o Pull Request. |
| **IaaS / PaaS / SaaS** | Modelli di servizio Cloud: infrastruttura virtuale (`IaaS`), piattaforma applicativa gestita (`PaaS`) o software pronto (`SaaS`). |
| **Immagine Docker** | Modello immutabile in sola lettura contenente runtime, librerie e codice da cui nascono uno o più container. |
| **Rete Bridge (DNS interno)** | Rete virtuale privata di Compose in cui i container si raggiungono usando il nome del servizio (`db`, `api-php`). |
| **Reverse Proxy** | Server frontale (es. Nginx/Caddy) che termina TLS su porta `443` (`HTTPS`/`WSS`) e smista le richieste ai container. |
| **Volume persistente** | Spazio di archiviazione gestito da Docker fuori dal filesystem effimero del container per conservare i dati del DB. |

---

## 8. Valutazione delle Fonti secondo il Criterio KSM

> Tabella unica delle fonti. **Categoria:** `Primaria` (standard e documentazione ufficiale, almeno 1 obbligatoria) oppure `Secondaria` (manuali e corsi universitari). Pesi KSM: **K 35% · S 40% · M 25%**. Il **Grado D** è sempre escluso.

| Fonte / Riferimento | Categoria | K — Knowledge (35%) | S — Skills & Methodology (40%) | M — Mindset & Motivation (25%) | Grado KSM |
| :--- | :--- | :--- | :--- | :--- | :---: |
| **[Docker Docs — Dockerfile & Compose Reference](https://docs.docker.com/reference/dockerfile/)** | Primaria | Specifica ufficiale di tutte le istruzioni `Dockerfile` e della rete/volumi Compose. | Coerente al 100% con i manifest di `codice/docker/`. | Documentazione ufficiale della piattaforma. | **Grado A** |
| **[GitHub Docs — Understanding GitHub Actions](https://docs.github.com/en/actions/about-github-actions/understanding-github-actions)** | Primaria | Riferimento ufficiale su workflow YAML, trigger `push`/`pull_request` e job runner. | Applicato direttamente in `.github/workflows/ci.yml` del corso. | Fonte ufficiale della piattaforma usata in classe. | **Grado A** |
| **[NIST SP 800-145 — The NIST Definition of Cloud Computing](https://csrc.nist.gov/pubs/sp/800/145/final)** | Primaria | Definizione standard internazionale e canonica di IaaS, PaaS e SaaS. | Terminologia esatta richiesta all'Esame di Stato in Sistemi e TPSIT. | Ente pubblico statunitense di standardizzazione (NIST). | **Grado A** |
| **[Humble & Farley — Continuous Delivery (Introduzione & Pipeline)](https://continuousdelivery.com/)** | Secondaria | Testo fondativo sui principi ingegneristici di CI/CD e build riproducibili. | Aiuta a motivare il valore aziendale dell'automazione dei test. | Manuale di riferimento internazionale triangolato con GitHub Docs. | **Grado B** |

---
*Autore: Prof. Marco R. Cristaldi · Realizzato con il supporto dell'intelligenza artificiale Google Gemini · Sistemi Distribuiti Moderni: WebSocket, REST API e DevOps · Modulo T11*
