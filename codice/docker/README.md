# Manifest Docker & Compose — Modulo T11 (Taglio Concettuale + Demo Docente)

Sui PC Windows del laboratorio scolastico **non è richiesta l'installazione di Docker**: gli studenti analizzano e completano questi file in VS Code, mentre il docente mostra l'avvio dell'intero stack con un solo comando su macchina demo o Codespace.

## Avvio demo docente
```bash
cp .env.example .env
docker compose --env-file .env up --build
```
- **Dashboard Web + API PHP:** `http://localhost:8080` e `http://localhost:8080/api/aule.php`
- **Server WebSocket Java:** `ws://localhost:8081`
- **MySQL 8.4 (rete interna `db:3306`, esposto su host `3307`):** inizializzato automaticamente da `../db/smart_campus.sql`.
