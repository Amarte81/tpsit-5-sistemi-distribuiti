'use strict';

/**
 * Smart Campus — Logica client Web (WebSocket nativo + Fetch REST API)
 * Nota di sicurezza: tutti i dati esterni vengono inseriti nel DOM con textContent
 * o nodi creati esplicitamente (MAI innerHTML diretto su stringhe non fidate).
 */

let ws = null;

const el = (id) => document.getElementById(id);

function setWsBadge(connected) {
  const badge = el('wsBadge');
  badge.textContent = connected ? 'WebSocket: Connesso' : 'WebSocket: Disconnesso';
  badge.className = 'badge ' + (connected ? 'badge-on' : 'badge-off');
}

/** Rendering sicuro di un breve report Markdown (titolo ###, elenco -, **grassetto**, `codice`) senza XSS. */
function appendSafeMarkdown(container, mdText) {
  const lines = String(mdText || '').split('\n');
  lines.forEach((rawLine) => {
    const line = rawLine.trim();
    if (!line) return;
    const block = document.createElement(line.startsWith('### ') ? 'strong' : 'div');
    const clean = line.replace(/^###\s+/, '').replace(/^-\s+/, '• ');
    block.textContent = clean.replace(/\*\*/g, '').replace(/`/g, '');
    container.appendChild(block);
  });
}

function appendLiveEvent(ev) {
  const feed = el('liveFeed');
  const li = document.createElement('li');
  const isAlarm = ev.tipo === 'ALLARME_SOGLIA';
  if (isAlarm) li.classList.add('alarm');

  const meta = document.createElement('div');
  meta.textContent = `[${ev.tipo || 'MSG'}] ${ev.aula || ''} · ${ev.timestamp || ''}`;
  meta.style.fontWeight = '700';
  meta.style.marginBottom = '0.25rem';
  li.appendChild(meta);

  if (ev.report_md) {
    appendSafeMarkdown(li, ev.report_md);
  } else {
    const raw = document.createElement('div');
    raw.textContent = JSON.stringify(ev);
    li.appendChild(raw);
  }

  feed.prepend(li);
  while (feed.children.length > 30) {
    feed.removeChild(feed.lastChild);
  }

  const banner = el('alertBanner');
  if (isAlarm) {
    banner.className = 'banner banner-alarm';
    banner.textContent = `ALLARME ${ev.aula}: ${ev.valore} ${ev.unita} (soglia ${ev.soglia} ${ev.unita})`;
  } else if (ev.tipo === 'TELEMETRIA') {
    banner.className = 'banner banner-ok';
    banner.textContent = `OK ${ev.aula}: ${ev.valore} ${ev.unita}`;
  }
}

function connectWs() {
  const url = el('wsUrl').value.trim();
  if (ws && ws.readyState === WebSocket.OPEN) {
    ws.close();
  }
  ws = new WebSocket(url);

  ws.addEventListener('open', () => {
    setWsBadge(true);
    appendLiveEvent({ tipo: 'INFO', aula: 'CLIENT', report_md: `Connesso a ${url}` });
  });

  ws.addEventListener('message', (event) => {
    try {
      const data = JSON.parse(event.data);
      appendLiveEvent(data);
    } catch {
      appendLiveEvent({ tipo: 'RAW', report_md: String(event.data) });
    }
  });

  ws.addEventListener('close', () => setWsBadge(false));
  ws.addEventListener('error', () => {
    setWsBadge(false);
    appendLiveEvent({ tipo: 'ERRORE', report_md: 'Connessione WebSocket non riuscita.' });
  });
}

function disconnectWs() {
  if (ws) {
    ws.close(1000, 'Disconnessione utente');
    ws = null;
  }
}

function applyFilter() {
  if (!ws || ws.readyState !== WebSocket.OPEN) {
    el('restStatus').textContent = 'Connettiti prima al server WebSocket.';
    return;
  }
  const aula = el('aulaFilter').value;
  ws.send(JSON.stringify({ tipo: 'ISCRIVI', aula }));
}

async function loadHistory() {
  const base = el('apiUrl').value.trim().replace(/\/+$/, '');
  const status = el('restStatus');
  status.textContent = `Richiesta GET ${base}/letture.php...`;

  try {
    const resp = await fetch(`${base}/letture.php?limit=25`);
    if (!resp.ok) {
      throw new Error(`HTTP ${resp.status}`);
    }
    const data = await resp.json();
    const tbody = el('historyBody');
    tbody.replaceChildren();

    (data.letture || []).forEach((row) => {
      const tr = document.createElement('tr');
      const cells = [
        String(row.id),
        String(row.codice_aula),
        String(row.sensore),
        `${row.valore} ${row.unita}`,
        row.in_allarme ? 'ALLARME' : 'OK',
        String(row.rilevato_il || '')
      ];
      cells.forEach((val) => {
        const td = document.createElement('td');
        td.textContent = val;
        tr.appendChild(td);
      });
      tbody.appendChild(tr);
    });

    status.textContent = `HTTP 200 OK · ${data.totale} letture caricate da PHP/MySQL.`;
  } catch (err) {
    status.textContent = `Errore REST GET: ${err.message}`;
  }
}

async function updateThreshold() {
  const base = el('apiUrl').value.trim().replace(/\/+$/, '');
  const token = el('apiToken').value.trim();
  const aula = el('sogliaAula').value;
  const sogliaCo2 = Number.parseInt(el('sogliaVal').value, 10);
  const status = el('restStatus');

  if (!Number.isInteger(sogliaCo2) || sogliaCo2 < 400 || sogliaCo2 > 5000) {
    status.textContent = 'Inserisci una soglia CO2 valida tra 400 e 5000 ppm.';
    return;
  }

  try {
    const resp = await fetch(`${base}/soglie.php`, {
      method: 'PUT',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${token}`
      },
      body: JSON.stringify({ aula, soglia_co2: sogliaCo2 })
    });
    const body = await resp.json();
    if (!resp.ok) {
      status.textContent = `Errore HTTP ${resp.status}: ${body.errore || 'Richiesta respinta'}`;
      return;
    }
    status.textContent = `HTTP 200 OK · Soglia ${aula} salvata a ${sogliaCo2} ppm.`;

    // Aggiorna in tempo reale anche il server WebSocket se connesso
    if (ws && ws.readyState === WebSocket.OPEN) {
      ws.send(JSON.stringify({ tipo: 'AGGIORNA_SOGLIA', aula, soglia: sogliaCo2 }));
    }
  } catch (err) {
    status.textContent = `Errore REST PUT: ${err.message}`;
  }
}

if (window.location.port === '8080') {
  el('apiUrl').value = `${window.location.origin}/api`;
}

el('btnWsConnect').addEventListener('click', connectWs);
el('btnWsDisconnect').addEventListener('click', disconnectWs);
el('btnApplyFilter').addEventListener('click', applyFilter);
el('btnLoadHistory').addEventListener('click', loadHistory);
el('btnSaveSoglia').addEventListener('click', updateThreshold);
