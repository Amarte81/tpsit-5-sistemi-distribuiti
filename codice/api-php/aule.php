<?php
declare(strict_types=1);

/**
 * Endpoint REST: /api/aule.php
 * - GET /api/aule.php                 -> elenco di tutte le aule con soglie e stato
 * - GET /api/aule.php?codice=LAB-INFO-2 -> dettaglio di una singola aula (404 se inesistente)
 */

require_once __DIR__ . '/common.php';
sc_setup_headers('GET, OPTIONS');

if (($_SERVER['REQUEST_METHOD'] ?? 'GET') !== 'GET') {
    sc_json_response(405, ['errore' => 'Metodo non consentito. Usa GET.']);
}

$pdo = sc_pdo();
$codice = isset($_GET['codice']) ? strtoupper(trim((string) $_GET['codice'])) : '';

if ($codice !== '') {
    $stmt = $pdo->prepare(
        'SELECT codice, nome, piano, soglia_co2, soglia_temp, stato, aggiornato_il
         FROM aule
         WHERE codice = :codice'
    );
    $stmt->execute([':codice' => $codice]);
    $aula = $stmt->fetch();

    if (!$aula) {
        sc_json_response(404, ['errore' => 'Aula non trovata', 'codice' => $codice]);
    }

    $aula['piano'] = (int) $aula['piano'];
    $aula['soglia_co2'] = (int) $aula['soglia_co2'];
    $aula['soglia_temp'] = (float) $aula['soglia_temp'];
    sc_json_response(200, ['aula' => $aula]);
}

$stmt = $pdo->query(
    'SELECT codice, nome, piano, soglia_co2, soglia_temp, stato, aggiornato_il
     FROM aule
     ORDER BY codice ASC'
);
$aule = $stmt->fetchAll();

foreach ($aule as &$a) {
    $a['piano'] = (int) $a['piano'];
    $a['soglia_co2'] = (int) $a['soglia_co2'];
    $a['soglia_temp'] = (float) $a['soglia_temp'];
}
unset($a);

sc_json_response(200, [
    'totale' => count($aule),
    'aule'   => $aule,
]);
