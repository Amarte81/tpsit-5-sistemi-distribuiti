'use strict';

/**
 * Smart Campus — Logica client Web (WebSocket nativo + Fetch REST API + Modalità Demo Offline LIM)
 * Nota di sicurezza: tutti i dati esterni vengono inseriti nel DOM con textContent
 * o nodi creati esplicitamente (MAI innerHTML diretto su stringhe non fidate).
 */

let ws = null;
let demoTimer = null;
let demoActive = false;
let demoFilter = 'ALL';
let demoNextId = 4;

const demoThresholds = {
  'LAB-INFO-1': 1000,
  'LAB-INFO-2': 1000,
  'AULA-MAGNA': 900,
  'LAB-TPSIT': 1000
};

const demoHistory = [
  { id: 3, codice_aula: 'AULA-MAGNA', sensore: 'TEMP', valore: 22.4, unita: '°C', in_allarme: false, rilevato_il: '2026-04-14 10:12:00' },
  { id: 2, codice_aula: 'LAB-INFO-2', sensore: 'CO2', valore: 1240, unita: 'ppm', in_allarme: true, rilevato_il: '2026-04-14 10:10:30' },
  { id: 1, codice_aula: 'LAB-INFO-1', sensore: 'CO2', valore: 680, unita: 'ppm', in_allarme: false, rilevato_il: '2026-04-14 10:09:00' }
];

const el = (id) => document.getElementById(id);

function setWsBadge(mode) {
  const badge = el('wsBadge');
  if (mode === 'demo') {
    badge.textContent = 'Modalità: DEMO OFFLINE';
    badge.className = 'badge badge-demo';
  } else if (mode === 'on') {
    badge.textContent = 'WebSocket: Connesso';
    badge.className = 'badge badge-on';
  } else {
    badge.textContent = 'WebSocket: Disconnesso';
    badge.className = 'badge badge-off';
  }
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

function renderHistoryRows(rows) {
  const tbody = el('historyBody');
  tbody.replaceChildren();
  (rows || []).forEach((row) => {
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
}

function stopDemoMode() {
  if (demoTimer) {
    clearInterval(demoTimer);
    demoTimer = null;
  }
  demoActive = false;
  const btn = el('btnToggleDemo');
  if (btn) {
    btn.textContent = '🧪 Avvia Demo Offline (LIM)';
    btn.classList.remove('active');
    btn.setAttribute('aria-pressed', 'false');
  }
  setWsBadge(ws && ws.readyState === WebSocket.OPEN ? 'on' : 'off');
}

function emitDemoTick() {
  const aule = ['LAB-INFO-1', 'LAB-INFO-2', 'AULA-MAGNA', 'LAB-TPSIT'];
  const aula = aule[Math.floor(Math.random() * aule.length)];
  const valore = 580 + Math.floor(Math.random() * 840);
  const soglia = demoThresholds[aula] || 1000;
  const inAllarme = valore > soglia;
  const nowIso = new Date().toISOString();

  if (inAllarme) {
    demoHistory.unshift({
      id: demoNextId++,
      codice_aula: aula,
      sensore: 'CO2',
      valore,
      unita: 'ppm',
      in_allarme: true,
      rilevato_il: nowIso.replace('T', ' ').slice(0, 19)
    });
    if (demoHistory.length > 25) demoHistory.pop();
    renderHistoryRows(demoHistory);
  }

  if (demoFilter !== 'ALL' && demoFilter !== aula) {
    return;
  }

  appendLiveEvent({
    tipo: inAllarme ? 'ALLARME_SOGLIA' : 'TELEMETRIA',
    aula,
    sensore: 'CO2',
    valore,
    unita: 'ppm',
    soglia,
    timestamp: nowIso,
    report_md: inAllarme
      ? `### Allarme CO2 — **${aula}**\n- Valore rilevato: \`${valore} ppm\` (soglia \`${soglia} ppm\`)\n- Azione consigliata: aerare il laboratorio per 10 minuti.`
      : `### Telemetria CO2 — **${aula}**\n- Valore regolare: \`${valore} ppm\` (soglia \`${soglia} ppm\`)`
  });
}

function toggleDemoMode() {
  if (demoActive) {
    stopDemoMode();
    el('restStatus').textContent = 'Modalità Demo Offline arrestata. Puoi collegarti a XAMPP e al server Java reale.';
    return;
  }
  disconnectWs();
  demoActive = true;
  demoFilter = el('aulaFilter').value;
  const btn = el('btnToggleDemo');
  btn.textContent = '⏹ Ferma Demo Offline';
  btn.classList.add('active');
  btn.setAttribute('aria-pressed', 'true');
  setWsBadge('demo');

  renderHistoryRows(demoHistory);
  el('restStatus').textContent = `DEMO OFFLINE attiva · ${demoHistory.length} letture simulate in memoria (nessun server richiesto).`;
  appendLiveEvent({
    tipo: 'INFO',
    aula: 'DEMO',
    timestamp: new Date().toISOString(),
    report_md: '### Modalità Demo Offline avviata\n- Simulazione live di **WebSocket Java** + **REST PHP/MySQL** per proiezione su LIM o GitHub Pages.'
  });
  emitDemoTick();
  demoTimer = setInterval(emitDemoTick, 2500);
}

function connectWs() {
  if (demoActive) stopDemoMode();
  const url = el('wsUrl').value.trim();
  if (ws && ws.readyState === WebSocket.OPEN) {
    ws.close();
  }
  ws = new WebSocket(url);

  ws.addEventListener('open', () => {
    setWsBadge('on');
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

  ws.addEventListener('close', () => {
    if (!demoActive) setWsBadge('off');
  });
  ws.addEventListener('error', () => {
    if (!demoActive) setWsBadge('off');
    appendLiveEvent({ tipo: 'ERRORE', report_md: 'Connessione WebSocket non riuscita (avvia SmartCampusWsServer oppure usa "Avvia Demo Offline").' });
  });
}

function disconnectWs() {
  if (ws) {
    ws.close(1000, 'Disconnessione utente');
    ws = null;
  }
}

function applyFilter() {
  const aula = el('aulaFilter').value;
  if (demoActive) {
    demoFilter = aula;
    appendLiveEvent({ tipo: 'INFO', aula, timestamp: new Date().toISOString(), report_md: `Filtro Demo impostato su **${aula}**` });
    return;
  }
  if (!ws || ws.readyState !== WebSocket.OPEN) {
    el('restStatus').textContent = 'Connettiti prima al server WebSocket (o attiva Demo Offline).';
    return;
  }
  ws.send(JSON.stringify({ tipo: 'ISCRIVI', aula }));
}

async function loadHistory() {
  if (demoActive) {
    renderHistoryRows(demoHistory);
    el('restStatus').textContent = `[DEMO HTTP 200 OK] ${demoHistory.length} letture caricate dallo storico simulato.`;
    return;
  }

  const base = el('apiUrl').value.trim().replace(/\/+$/, '');
  const status = el('restStatus');
  status.textContent = `Richiesta GET ${base}/letture.php...`;

  try {
    const resp = await fetch(`${base}/letture.php?limit=25`);
    if (!resp.ok) {
      throw new Error(`HTTP ${resp.status}`);
    }
    const data = await resp.json();
    renderHistoryRows(data.letture || []);
    status.textContent = `HTTP 200 OK · ${data.totale} letture caricate da PHP/MySQL.`;
  } catch (err) {
    status.textContent = `Errore REST GET: ${err.message} (verifica XAMPP oppure usa "Avvia Demo Offline").`;
  }
}

async function updateThreshold() {
  const token = el('apiToken').value.trim();
  const aula = el('sogliaAula').value;
  const sogliaCo2 = Number.parseInt(el('sogliaVal').value, 10);
  const status = el('restStatus');

  if (!Number.isInteger(sogliaCo2) || sogliaCo2 < 400 || sogliaCo2 > 5000) {
    status.textContent = 'HTTP 422 · Inserisci una soglia CO2 valida tra 400 e 5000 ppm.';
    return;
  }

  if (demoActive) {
    if (token !== 'SMART-CAMPUS-2026-DEMO') {
      status.textContent = '[DEMO HTTP 401 Unauthorized] Token Bearer non valido (usa SMART-CAMPUS-2026-DEMO).';
      return;
    }
    demoThresholds[aula] = sogliaCo2;
    status.textContent = `[DEMO HTTP 200 OK] Soglia ${aula} aggiornata a ${sogliaCo2} ppm in memoria.`;
    appendLiveEvent({
      tipo: 'AGGIORNA_SOGLIA',
      aula,
      soglia: sogliaCo2,
      timestamp: new Date().toISOString(),
      report_md: `### Soglia aggiornata — **${aula}**\n- Nuova soglia CO2: \`${sogliaCo2} ppm\``
    });
    return;
  }

  const base = el('apiUrl').value.trim().replace(/\/+$/, '');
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

el('btnToggleDemo')?.addEventListener('click', toggleDemoMode);
el('btnWsConnect').addEventListener('click', connectWs);
el('btnWsDisconnect').addEventListener('click', disconnectWs);
el('btnApplyFilter').addEventListener('click', applyFilter);
el('btnLoadHistory').addEventListener('click', loadHistory);
el('btnSaveSoglia').addEventListener('click', updateThreshold);

// Se aperta con ?demo=1 (es. dal bottone rapido dell'hub GitHub Pages), avvia subito la Demo!
if (new URLSearchParams(window.location.search).get('demo') === '1') {
  toggleDemoMode();
}
