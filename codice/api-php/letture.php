<?php
declare(strict_types=1);

/**
 * Endpoint REST: /api/letture.php
 * - GET  /api/letture.php[?aula=LAB-INFO-2&limit=20] -> storico letture (pubblico in lettura)
 * - POST /api/letture.php                            -> salva una nuova lettura/allarme (richiede Bearer Token / X-API-Key)
 */

require_once __DIR__ . '/common.php';
sc_setup_headers('GET, POST, OPTIONS');

$method = $_SERVER['REQUEST_METHOD'] ?? 'GET';
$pdo = sc_pdo();

if ($method === 'GET') {
    $aula = isset($_GET['aula']) ? strtoupper(trim((string) $_GET['aula'])) : '';
    $limit = filter_var($_GET['limit'] ?? 25, FILTER_VALIDATE_INT, [
        'options' => ['min_range' => 1, 'max_range' => 100],
    ]);
    if ($limit === false) {
        $limit = 25;
    }

    if ($aula !== '') {
        $stmt = $pdo->prepare(
            'SELECT id, codice_aula, sensore, valore, unita, in_allarme, report_md, rilevato_il
             FROM letture
             WHERE codice_aula = :aula
             ORDER BY rilevato_il DESC, id DESC
             LIMIT :lim'
        );
        $stmt->bindValue(':aula', $aula, PDO::PARAM_STR);
        $stmt->bindValue(':lim', $limit, PDO::PARAM_INT);
        $stmt->execute();
    } else {
        $stmt = $pdo->prepare(
            'SELECT id, codice_aula, sensore, valore, unita, in_allarme, report_md, rilevato_il
             FROM letture
             ORDER BY rilevato_il DESC, id DESC
             LIMIT :lim'
        );
        $stmt->bindValue(':lim', $limit, PDO::PARAM_INT);
        $stmt->execute();
    }

    $rows = $stmt->fetchAll();
    foreach ($rows as &$r) {
        $r['id'] = (int) $r['id'];
        $r['valore'] = (float) $r['valore'];
        $r['in_allarme'] = (bool) $r['in_allarme'];
    }
    unset($r);

    sc_json_response(200, [
        'totale'  => count($rows),
        'filtro'  => $aula !== '' ? $aula : null,
        'letture' => $rows,
    ]);
}

if ($method === 'POST') {
    sc_require_token();
    $input = sc_read_json_body();

    $codiceAula = strtoupper(trim((string) ($input['aula'] ?? $input['codice_aula'] ?? '')));
    $sensore = strtoupper(trim((string) ($input['sensore'] ?? 'CO2')));
    $valoreRaw = $input['valore'] ?? null;
    $defaultUnita = match ($sensore) {
        'TEMP'   => '°C',
        'RUMORE' => 'dB',
        default  => 'ppm',
    };
    $unita = trim((string) ($input['unita'] ?? $defaultUnita));

    if ($codiceAula === '' || !in_array($sensore, ['CO2', 'TEMP', 'RUMORE'], true) || !is_numeric($valoreRaw)) {
        sc_json_response(422, [
            'errore' => 'Dati lettura non validi',
            'campi_attesi' => ['aula (string)', 'sensore (CO2|TEMP|RUMORE)', 'valore (number)'],
        ]);
    }

    $valore = (float) $valoreRaw;
    if ($valore < 0 || $valore > 10000) {
        sc_json_response(422, ['errore' => 'Valore fuori intervallo ammesso (0..10000)']);
    }

    // Verifica che l'aula esista e recupera la soglia
    $stmtAula = $pdo->prepare('SELECT codice, soglia_co2, soglia_temp FROM aule WHERE codice = :codice');
    $stmtAula->execute([':codice' => $codiceAula]);
    $aulaRow = $stmtAula->fetch();

    if (!$aulaRow) {
        sc_json_response(404, ['errore' => 'Aula inesistente', 'aula' => $codiceAula]);
    }

    $soglia = match ($sensore) {
        'TEMP'   => (float) $aulaRow['soglia_temp'],
        'RUMORE' => 75.0,
        default  => (float) $aulaRow['soglia_co2'],
    };
    $inAllarme = $valore > $soglia ? 1 : 0;

    $reportMd = isset($input['report_md']) && is_string($input['report_md']) && trim($input['report_md']) !== ''
        ? trim($input['report_md'])
        : sprintf(
            "### %s %s — **%s**\n- Valore rilevato: `%s %s` (soglia `%s %s`)",
            $inAllarme ? 'Allarme' : 'Rilevazione',
            $sensore,
            $codiceAula,
            $valore,
            $unita,
            $soglia,
            $unita
        );

    $pdo->beginTransaction();
    try {
        $ins = $pdo->prepare(
            'INSERT INTO letture (codice_aula, sensore, valore, unita, in_allarme, report_md)
             VALUES (:aula, :sensore, :valore, :unita, :allarme, :report)'
        );
        $ins->execute([
            ':aula'    => $codiceAula,
            ':sensore' => $sensore,
            ':valore'  => $valore,
            ':unita'   => $unita,
            ':allarme' => $inAllarme,
            ':report'  => $reportMd,
        ]);
        $newId = (int) $pdo->lastInsertId();

        $upd = $pdo->prepare('UPDATE aule SET stato = :stato WHERE codice = :codice');
        $upd->execute([
            ':stato'  => $inAllarme ? 'ALLARME' : 'OK',
            ':codice' => $codiceAula,
        ]);
        $pdo->commit();
    } catch (Throwable $e) {
        $pdo->rollBack();
        sc_json_response(500, ['errore' => 'Errore durante il salvataggio della lettura']);
    }

    sc_json_response(201, [
        'messaggio'  => 'Lettura salvata correttamente',
        'id'         => $newId,
        'aula'       => $codiceAula,
        'sensore'    => $sensore,
        'valore'     => $valore,
        'soglia'     => $soglia,
        'in_allarme' => (bool) $inAllarme,
        'report_md'  => $reportMd,
    ]);
}

sc_json_response(405, ['errore' => 'Metodo non consentito. Usa GET oppure POST.']);
