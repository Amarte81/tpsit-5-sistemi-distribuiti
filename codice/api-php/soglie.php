<?php
declare(strict_types=1);

/**
 * Endpoint REST: /api/soglie.php
 * - PUT /api/soglie.php -> aggiorna in modo idempotente la soglia CO2 o temperatura di un'aula
 *   Richiede header Authorization: Bearer <token> oppure X-API-Key: <token>
 *   Body JSON esempio: { "aula": "LAB-INFO-2", "soglia_co2": 950 }
 */

require_once __DIR__ . '/common.php';
sc_setup_headers('PUT, OPTIONS');

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') !== 'PUT') {
    sc_json_response(405, ['errore' => 'Metodo non consentito. Usa PUT per aggiornare una soglia.']);
}

sc_require_token();
$input = sc_read_json_body();

$codiceAula = strtoupper(trim((string) ($input['aula'] ?? $input['codice'] ?? '')));
$sogliaCo2 = isset($input['soglia_co2'])
    ? filter_var($input['soglia_co2'], FILTER_VALIDATE_INT, ['options' => ['min_range' => 400, 'max_range' => 5000]])
    : null;
$sogliaTemp = isset($input['soglia_temp']) && is_numeric($input['soglia_temp'])
    ? (float) $input['soglia_temp']
    : null;

if ($codiceAula === '' || ($sogliaCo2 === null && $sogliaTemp === null)) {
    sc_json_response(422, [
        'errore' => 'Parametri mancanti: specifica "aula" e almeno "soglia_co2" (400..5000) o "soglia_temp" (15..45)',
    ]);
}

if ($sogliaCo2 === false) {
    sc_json_response(422, ['errore' => 'soglia_co2 deve essere un intero compreso tra 400 e 5000 ppm']);
}

if ($sogliaTemp !== null && ($sogliaTemp < 15.0 || $sogliaTemp > 45.0)) {
    sc_json_response(422, ['errore' => 'soglia_temp deve essere compresa tra 15.0 e 45.0 °C']);
}

$pdo = sc_pdo();
$check = $pdo->prepare('SELECT codice, soglia_co2, soglia_temp FROM aule WHERE codice = :codice');
$check->execute([':codice' => $codiceAula]);
$existing = $check->fetch();

if (!$existing) {
    sc_json_response(404, ['errore' => 'Aula non trovata', 'aula' => $codiceAula]);
}

$newCo2 = $sogliaCo2 !== null ? (int) $sogliaCo2 : (int) $existing['soglia_co2'];
$newTemp = $sogliaTemp !== null ? $sogliaTemp : (float) $existing['soglia_temp'];

$upd = $pdo->prepare(
    'UPDATE aule
     SET soglia_co2 = :co2, soglia_temp = :temp
     WHERE codice = :codice'
);
$upd->execute([
    ':co2'    => $newCo2,
    ':temp'   => $newTemp,
    ':codice' => $codiceAula,
]);

sc_json_response(200, [
    'messaggio'   => 'Soglie aggiornate correttamente',
    'aula'        => $codiceAula,
    'soglia_co2'  => $newCo2,
    'soglia_temp' => $newTemp,
]);
