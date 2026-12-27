<?php
declare(strict_types=1);

/**
 * Smart Campus — Template di configurazione locale (XAMPP / Docker)
 *
 * ISTRUZIONI:
 * 1. Copia questo file in `config.php` nella stessa cartella.
 * 2. NON fare mai commit di `config.php` su GitHub (è già protetto da .gitignore).
 * 3. In Docker i parametri vengono letti automaticamente dalle variabili d'ambiente.
 */
return [
    'db_host'        => getenv('DB_HOST') ?: '127.0.0.1',
    'db_port'        => getenv('DB_PORT') ?: '3306',
    'db_name'        => getenv('DB_NAME') ?: 'smart_campus',
    'db_user'        => getenv('DB_USER') ?: 'root',
    'db_pass'        => getenv('DB_PASS') !== false ? (string) getenv('DB_PASS') : '',
    'api_token'      => getenv('API_TOKEN') ?: 'SMART-CAMPUS-2026-DEMO',
    'allowed_origin' => getenv('ALLOWED_ORIGIN') ?: 'http://localhost',
];
