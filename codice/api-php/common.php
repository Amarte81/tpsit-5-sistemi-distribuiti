<?php
declare(strict_types=1);

/**
 * Funzioni comuni per le micro-API REST stateless di Smart Campus:
 * - Intestazioni JSON UTF-8 e CORS controllato
 * - Connessione PDO sicura (Prepared Statements nativi, errori come eccezioni)
 * - Autenticazione stateless con Authorization: Bearer <token> oppure X-API-Key
 */

function sc_config(): array
{
    static $cfg = null;
    if ($cfg !== null) {
        return $cfg;
    }
    $localFile = __DIR__ . '/config.php';
    $cfg = file_exists($localFile)
        ? require $localFile
        : require __DIR__ . '/config.example.php';
    return $cfg;
}

function sc_setup_headers(string $allowedMethods = 'GET, POST, PUT, OPTIONS'): void
{
    $cfg = sc_config();
    $origin = $_SERVER['HTTP_ORIGIN'] ?? '';
    $allowed = $cfg['allowed_origin'];

    // Consente l'origine configurata oppure localhost su qualsiasi porta in sviluppo
    if ($origin !== '' && ($origin === $allowed || preg_match('#^http://(localhost|127\.0\.0\.1)(:\d+)?$#', $origin) === 1)) {
        header('Access-Control-Allow-Origin: ' . $origin);
        header('Vary: Origin');
    } else {
        header('Access-Control-Allow-Origin: ' . $allowed);
    }

    header('Access-Control-Allow-Methods: ' . $allowedMethods);
    header('Access-Control-Allow-Headers: Content-Type, Authorization, X-API-Key');
    header('Content-Type: application/json; charset=utf-8');

    // Risposta immediata alle richieste preflight CORS del browser
    if (($_SERVER['REQUEST_METHOD'] ?? 'GET') === 'OPTIONS') {
        http_response_code(204);
        exit;
    }
}

function sc_json_response(int $statusCode, array $payload): void
{
    http_response_code($statusCode);
    echo json_encode($payload, JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES | JSON_PRETTY_PRINT);
    exit;
}

function sc_read_json_body(): array
{
    $raw = (string) file_get_contents('php://input');
    if (trim($raw) === '') {
        sc_json_response(400, ['errore' => 'Corpo della richiesta JSON mancante']);
    }
    $decoded = json_decode($raw, true);
    if (!is_array($decoded)) {
        sc_json_response(400, ['errore' => 'Payload JSON non valido: ' . json_last_error_msg()]);
    }
    return $decoded;
}

function sc_get_header(string $name): string
{
    $serverKey = 'HTTP_' . strtoupper(str_replace('-', '_', $name));
    if (!empty($_SERVER[$serverKey])) {
        return trim((string) $_SERVER[$serverKey]);
    }
    if (strcasecmp($name, 'Authorization') === 0 && !empty($_SERVER['REDIRECT_HTTP_AUTHORIZATION'])) {
        return trim((string) $_SERVER['REDIRECT_HTTP_AUTHORIZATION']);
    }
    // Fallback fondamentale su Apache/XAMPP dove HTTP_AUTHORIZATION può non essere popolato
    if (function_exists('getallheaders')) {
        foreach (getallheaders() as $k => $v) {
            if (strcasecmp((string) $k, $name) === 0) {
                return trim((string) $v);
            }
        }
    }
    return '';
}

function sc_require_token(): void
{
    $cfg = sc_config();
    $expected = (string) $cfg['api_token'];

    $authHeader = sc_get_header('Authorization');
    $apiKeyHeader = sc_get_header('X-API-Key');

    $provided = '';
    if (stripos($authHeader, 'Bearer ') === 0) {
        $provided = trim(substr($authHeader, 7));
    } elseif ($apiKeyHeader !== '') {
        $provided = $apiKeyHeader;
    }

    if ($provided === '' || !hash_equals($expected, $provided)) {
        sc_json_response(401, [
            'errore' => 'Autenticazione richiesta o token non valido',
            'dettaglio' => 'Invia header "Authorization: Bearer <token>" oppure "X-API-Key: <token>"',
        ]);
    }
}

function sc_pdo(): PDO
{
    static $pdo = null;
    if ($pdo !== null) {
        return $pdo;
    }
    $cfg = sc_config();
    $dsn = sprintf(
        'mysql:host=%s;port=%s;dbname=%s;charset=utf8mb4',
        $cfg['db_host'],
        $cfg['db_port'],
        $cfg['db_name']
    );
    try {
        $pdo = new PDO($dsn, $cfg['db_user'], $cfg['db_pass'], [
            PDO::ATTR_ERRMODE            => PDO::ERRMODE_EXCEPTION,
            PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
            PDO::ATTR_EMULATE_PREPARES   => false,
        ]);
        return $pdo;
    } catch (PDOException $e) {
        sc_json_response(500, [
            'errore' => 'Connessione al database non riuscita',
            'suggerimento' => 'Verifica che MySQL sia avviato su XAMPP e che smart_campus.sql sia stato importato.',
        ]);
    }
}
