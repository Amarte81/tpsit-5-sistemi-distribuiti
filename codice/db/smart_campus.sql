-- ============================================================================
-- Smart Campus — Schema Database MySQL 8+ (XAMPP)
-- Corso TPSIT 5ª ITIS Informatica · Prof. Marco R. Cristaldi
-- Importa questo file da phpMyAdmin oppure con: mysql -u root < smart_campus.sql
-- ============================================================================

CREATE DATABASE IF NOT EXISTS smart_campus
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE smart_campus;

-- 1. Tabella Aule e Soglie di allarme CO2 (ppm) / Temperatura (°C)
CREATE TABLE IF NOT EXISTS aule (
  codice VARCHAR(20) PRIMARY KEY,
  nome VARCHAR(80) NOT NULL,
  piano TINYINT NOT NULL DEFAULT 0,
  soglia_co2 INT NOT NULL DEFAULT 1000,
  soglia_temp DECIMAL(4,1) NOT NULL DEFAULT 27.0,
  stato ENUM('OK', 'ALLARME', 'OFFLINE') NOT NULL DEFAULT 'OK',
  aggiornato_il TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 2. Tabella Storico Letture e Allarmi ricevuti via REST API
CREATE TABLE IF NOT EXISTS letture (
  id INT AUTO_INCREMENT PRIMARY KEY,
  codice_aula VARCHAR(20) NOT NULL,
  sensore ENUM('CO2', 'TEMP', 'RUMORE') NOT NULL DEFAULT 'CO2',
  valore DECIMAL(8,2) NOT NULL,
  unita VARCHAR(12) NOT NULL DEFAULT 'ppm',
  in_allarme TINYINT(1) NOT NULL DEFAULT 0,
  report_md TEXT NULL,
  rilevato_il TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_letture_aula
    FOREIGN KEY (codice_aula) REFERENCES aule(codice)
    ON UPDATE CASCADE ON DELETE CASCADE,
  INDEX idx_letture_aula_data (codice_aula, rilevato_il)
) ENGINE=InnoDB;

-- Dati iniziali dimostrativi (idempotenti)
INSERT INTO aule (codice, nome, piano, soglia_co2, soglia_temp, stato) VALUES
  ('LAB-INFO-1', 'Laboratorio Informatica 1', 1, 1000, 27.0, 'OK'),
  ('LAB-INFO-2', 'Laboratorio Informatica 2', 1, 1000, 26.5, 'OK'),
  ('AULA-MAGNA', 'Aula Magna Conferenze', 0, 900, 26.0, 'OK'),
  ('LAB-TPSIT', 'Laboratorio Sistemi e TPSIT', 2, 1000, 27.0, 'OK')
ON DUPLICATE KEY UPDATE nome = VALUES(nome);

INSERT IGNORE INTO letture (id, codice_aula, sensore, valore, unita, in_allarme, report_md) VALUES
  (1, 'LAB-INFO-1', 'CO2', 680.00, 'ppm', 0, '### Stato regolare — **LAB-INFO-1**\n- CO2: `680 ppm` (soglia `1000 ppm`)'),
  (2, 'LAB-INFO-2', 'CO2', 1240.00, 'ppm', 1, '### Allarme CO2 — **LAB-INFO-2**\n- Valore rilevato: `1240 ppm` (soglia `1000 ppm`)\n- Azione consigliata: aprire le finestre per 10 minuti.'),
  (3, 'AULA-MAGNA', 'TEMP', 22.40, '°C', 0, '### Stato regolare — **AULA-MAGNA**\n- Temperatura: `22.4 °C` (soglia `26.0 °C`)');
