<?php
declare(strict_types=1);

/**
 * Palestra T9 (Simulazione pubblica) — Endpoint REST stato dispositivi di aula.
 * Completa i 3 TODO seguendo le convenzioni di codice/api-php/common.php.
 */

require_once __DIR__ . '/../api-php/common.php';
sc_setup_headers('GET, POST, OPTIONS');

$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';
$pdo = sc_pdo();

if ($method === 'GET') {
    $codice = isset($_GET['codice']) ? strtoupper(trim((string) $_GET['codice'])) : '';

    // TODO 1: se $codice è valorizzato, esegui una query PDO parametrizzata su `aule`
    // e restituisci 404 JSON se l'aula non esiste, oppure 200 con ['aula' => $row].
    if ($codice !== '') {
        sc_json_response(501, ['errore' => 'TODO 1 non ancora completato', 'codice' => $codice]);
    }

    $rows = $pdo->query('SELECT codice, nome, stato, soglia_co2 FROM aule ORDER BY codice')->fetchAll();
    sc_json_response(200, ['totale' => count($rows), 'aule' => $rows]);
}

if ($method === 'POST') {
    // TODO 2: proteggi questo endpoint verificando l'header X-API-Key / Bearer Token con sc_require_token()

    $input = sc_read_json_body();
    // TODO 3: valida 'aula' e 'stato' (ammessi solo 'OK', 'ALLARME', 'OFFLINE'),
    // aggiorna la tabella `aule` con Prepared Statement e restituisci 200 (o 404 se aula inesistente).
    sc_json_response(501, ['errore' => 'TODO 3 non ancora completato', 'ricevuto' => $input]);
}

sc_json_response(405, ['errore' => 'Metodo non consentito']);
