# Codice di Riferimento — Progetto *Smart Campus*

Questa cartella contiene l'intero codice didattico funzionante e testato del percorso **TPSIT 5ª — Sistemi Distribuiti Moderni**.

## Avvio rapido su PC Windows scolastico (XAMPP + JDK 11+)

### 1. Database MySQL e Micro-API REST PHP (XAMPP — 1 clic!)
1. Avvia **Apache** e **MySQL** dal Pannello di Controllo di XAMPP.
2. Importa una sola volta `db/smart_campus.sql` da **phpMyAdmin** (`http://localhost/phpmyadmin`).
3. Fai doppio clic su **`installa_su_xampp.bat`**: copia automaticamente `api-php/` e `client-web/` in `C:\xampp\htdocs\smart-campus\` e crea `config.php` da `config.example.php` (senza sovrascriverlo se esiste già).
4. Verifica da browser: `http://localhost/smart-campus/api/aule.php` → risposta JSON `200 OK` (vedi contratto completo in [`API.md`](API.md)).

### 2. Server WebSocket Java puro + Simulatore Sensori (Zero JAR WebSocket!)
1. Apri `ws-java/` ed esegui `avvia_server.bat` (usa `MiniWebSocketServer.java` in Java standard e il solo `lib/gson-2.11.0.jar`). Se `API_BASE_URL` è attivo, al boot sincronizza automaticamente le soglie CO2 salvate su MySQL via `GET /api/aule.php`.
2. Apri un secondo terminale ed esegui `avvia_simulatore.bat` per generare telemetria CO2 live ogni 3 secondi.

### 3. Client Eterogenei (Interoperabilità Reale + Modalità Demo Offline)
- **Client Desktop Java Swing:** esegui `client-swing/avvia_client_swing.bat` (usa `java.net.http.WebSocket` e `java.net.http.HttpClient` nativi di JDK 11+).
- **Dashboard Web:** apri `http://localhost/smart-campus/web/index.html` (installata dallo script `.bat`). Quando la proietti alla LIM o da **GitHub Pages** senza server locali, premi **"🧪 Avvia Demo Offline (LIM)"** per simulare in tempo reale sia WebSocket sia REST!

### 4. Sfide, Palestra e DevOps
- `ai-audit-sfida/`: modulo con 5 bug intenzionali per la code review critica di **T10**.
- `verifica-t9-palestra/`: simulazione pubblica di allenamento per la verifica intermedia **T9**.
- `docker/`: `Dockerfile` e `docker-compose.yml` didattici per **T11** (lettura/scrittura guidata + demo docente).
- `tests/`: script `smoke_test.ps1` / `smoke_test.sh` e test automatico `WsEndToEndTest.java`.
