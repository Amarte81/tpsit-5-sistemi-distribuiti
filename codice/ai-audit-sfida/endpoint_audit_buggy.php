<?php
declare(strict_types=1);

/**
 * FILE DIDATTICO INTENZIONALMENTE DIFETTOSO — Modulo T10 (Audit Codice IA)
 * Trova i bug di sicurezza e di progettazione REST introdotti da un prompt ingenuo!
 */

// BUG DIDATTICO #1 (CORS cieco in produzione)
header('Access-Control-Allow-Origin: *');
header('Content-Type: application/json; charset=utf-8');

$aula = $_GET['aula'] ?? '';
if ($aula === '') {
    // BUG DIDATTICO #2 (Status HTTP sbagliato: risponde 200 OK invece di 400 Bad Request!)
    http_response_code(200);
    echo json_encode(['errore' => 'Parametro aula mancante']);
    exit;
}

$pdo = new PDO('mysql:host=127.0.0.1;dbname=smart_campus;charset=utf8mb4', 'root', '');

// BUG DIDATTICO #3 (SQL Injection! Concatenazione diretta invece di Prepared Statement PDO)
$sql = "SELECT id, codice_aula, valore FROM letture WHERE codice_aula = '" . $aula . "' ORDER BY id DESC LIMIT 10";
$rows = $pdo->query($sql)->fetchAll(PDO::FETCH_ASSOC);

echo json_encode(['letture' => $rows]);
