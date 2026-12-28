-- =====================================================================
-- IRON - E-commerce hardware/elettronica (TSW 2024/25)
-- Schema derived from ER_IRONV1.1 + review fixes (approved 2026-12-27)
-- Target: MySQL 8.x, InnoDB, utf8mb4
-- =====================================================================
DROP DATABASE IF EXISTS iron;
CREATE DATABASE iron CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE iron;

-- ---------------------------------------------------------------------
-- UTENTE  (ER: Utente) - password stored only as salted hash
-- ---------------------------------------------------------------------
CREATE TABLE utente (
  id_utente      INT AUTO_INCREMENT PRIMARY KEY,
  username       VARCHAR(50)  NOT NULL UNIQUE,
  email          VARCHAR(255) NOT NULL UNIQUE,          -- AJAX availability check
  password_hash  CHAR(128)    NOT NULL,                 -- SHA-512 hex
  password_salt  CHAR(32)     NOT NULL,                 -- 16 random bytes hex
  nome           VARCHAR(80)  NOT NULL,
  cognome        VARCHAR(80)  NOT NULL,
  is_admin       BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- INDIRIZZO  (ER: Indirizzo, Utente 1 --- N Indirizzo)
-- Hard delete is safe: orders keep their own address snapshot.
-- ---------------------------------------------------------------------
CREATE TABLE indirizzo (
  id_indirizzo   INT AUTO_INCREMENT PRIMARY KEY,
  id_utente      INT          NOT NULL,
  nome           VARCHAR(80)  NOT NULL,
  cognome        VARCHAR(80)  NOT NULL,
  via            VARCHAR(150) NOT NULL,
  numero_civico  VARCHAR(10)  NOT NULL,
  cap            CHAR(5)      NOT NULL,
  citta          VARCHAR(100) NOT NULL,
  provincia      CHAR(2)      NOT NULL,
  cellulare      VARCHAR(20)  NOT NULL,
  is_default     BOOLEAN      NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_indirizzo_utente FOREIGN KEY (id_utente)
    REFERENCES utente(id_utente) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- METODO_PAGAMENTO  (NEW - required by proposal: user edits payment method)
-- Never store full PAN or CVV: only masked data.
-- ---------------------------------------------------------------------
CREATE TABLE metodo_pagamento (
  id_metodo      INT AUTO_INCREMENT PRIMARY KEY,
  id_utente      INT          NOT NULL,
  tipo           ENUM('CARTA','PAYPAL','BONIFICO') NOT NULL,
  titolare       VARCHAR(160) NULL,
  ultime_cifre   CHAR(4)      NULL,                     -- CARTA only
  scadenza       CHAR(7)      NULL,                     -- 'MM/YYYY', CARTA only
  email_paypal   VARCHAR(255) NULL,                     -- PAYPAL only
  is_default     BOOLEAN      NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_metodo_utente FOREIGN KEY (id_utente)
    REFERENCES utente(id_utente) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- CATEGORIA  (NEW - proposal: navigation/search by category)
-- ---------------------------------------------------------------------
CREATE TABLE categoria (
  id_categoria   INT AUTO_INCREMENT PRIMARY KEY,
  nome           VARCHAR(100) NOT NULL UNIQUE,
  descrizione    VARCHAR(255) NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- PRODOTTO  (ER: Prodotto) + soft delete + image + category
-- prezzo = net price (imponibile); iva = current VAT %.
-- ---------------------------------------------------------------------
CREATE TABLE prodotto (
  id_prodotto    INT AUTO_INCREMENT PRIMARY KEY,
  id_categoria   INT           NULL,
  nome           VARCHAR(150)  NOT NULL,
  descrizione    TEXT          NULL,
  prezzo         DECIMAL(10,2) NOT NULL CHECK (prezzo >= 0),
  iva            DECIMAL(4,2)  NOT NULL DEFAULT 22.00 CHECK (iva >= 0),
  disponibilita  INT           NOT NULL DEFAULT 0 CHECK (disponibilita >= 0),
  immagine       VARCHAR(255)  NULL,
  is_deleted     BOOLEAN       NOT NULL DEFAULT FALSE,  -- admin "delete" = UPDATE is_deleted=1
  created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_prodotto_categoria FOREIGN KEY (id_categoria)
    REFERENCES categoria(id_categoria) ON DELETE SET NULL,
  INDEX idx_prodotto_nome (nome)                        -- search suggestions
) ENGINE=InnoDB;

-- The shopping cart is NOT a table: it lives in the HTTP session (model.Carrello),
-- for guests and logged users, and becomes ordine + dettaglio_ordine at checkout.

-- ---------------------------------------------------------------------
-- ORDINE  (ER: Ordine, Utente 1 --- N Ordine)
-- Shipping address is SNAPSHOTTED (invoice must not change if user edits address).
-- RESTRICT on utente: order history cannot be wiped by deleting a user.
-- ---------------------------------------------------------------------
CREATE TABLE ordine (
  id_ordine        INT AUTO_INCREMENT PRIMARY KEY,
  id_utente        INT           NOT NULL,
  data_ordine      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  stato            ENUM('IN_ELABORAZIONE','SPEDITO','CONSEGNATO','ANNULLATO')
                                 NOT NULL DEFAULT 'IN_ELABORAZIONE',
  totale           DECIMAL(10,2) NOT NULL,              -- incl. VAT + shipping
  sped_nome        VARCHAR(80)   NOT NULL,
  sped_cognome     VARCHAR(80)   NOT NULL,
  sped_via         VARCHAR(150)  NOT NULL,
  sped_civico      VARCHAR(10)   NOT NULL,
  sped_cap         CHAR(5)       NOT NULL,
  sped_citta       VARCHAR(100)  NOT NULL,
  sped_provincia   CHAR(2)       NOT NULL,
  sped_cellulare   VARCHAR(20)   NOT NULL,
  CONSTRAINT fk_ordine_utente FOREIGN KEY (id_utente)
    REFERENCES utente(id_utente) ON DELETE RESTRICT,
  INDEX idx_ordine_data (data_ordine)                  -- admin: orders by date
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- DETTAGLIO_ORDINE  (ER: relationship "Include" Quantita, Prezzo)
-- Snapshot of name, unit price AND VAT at purchase time.
-- RESTRICT on prodotto: past orders block a hard delete -> use is_deleted.
-- ---------------------------------------------------------------------
CREATE TABLE dettaglio_ordine (
  id_dettaglio     INT AUTO_INCREMENT PRIMARY KEY,
  id_ordine        INT           NOT NULL,
  id_prodotto      INT           NOT NULL,
  nome_prodotto    VARCHAR(150)  NOT NULL,
  quantita         INT           NOT NULL CHECK (quantita > 0),
  prezzo_unitario  DECIMAL(10,2) NOT NULL,              -- net, at purchase time
  iva              DECIMAL(4,2)  NOT NULL,              -- VAT %, at purchase time
  CONSTRAINT fk_dettaglio_ordine   FOREIGN KEY (id_ordine)   REFERENCES ordine(id_ordine)     ON DELETE CASCADE,
  CONSTRAINT fk_dettaglio_prodotto FOREIGN KEY (id_prodotto) REFERENCES prodotto(id_prodotto) ON DELETE RESTRICT,
  UNIQUE KEY uq_ordine_prodotto (id_ordine, id_prodotto)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- SPEDIZIONE  (ER: weak entity on Ordine, "Trasporta")
-- ---------------------------------------------------------------------
CREATE TABLE spedizione (
  id_ordine         INT           PRIMARY KEY,
  tipo              ENUM('STANDARD','EXPRESS') NOT NULL DEFAULT 'STANDARD',
  spese             DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  consegna_stimata  DATE          NULL,
  CONSTRAINT fk_spedizione_ordine FOREIGN KEY (id_ordine)
    REFERENCES ordine(id_ordine) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- PAGAMENTO  (ER: weak entity on Ordine, "Fattura") - snapshot of method used
-- ---------------------------------------------------------------------
CREATE TABLE pagamento (
  id_ordine        INT           PRIMARY KEY,
  importo          DECIMAL(10,2) NOT NULL,
  data_pagamento   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  metodo           ENUM('CARTA','PAYPAL','BONIFICO') NOT NULL,
  riferimento      VARCHAR(100)  NULL,                  -- e.g. '**** 1234' / PayPal email
  CONSTRAINT fk_pagamento_ordine FOREIGN KEY (id_ordine)
    REFERENCES ordine(id_ordine) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- Seed (categories only; admin user is created by a Java utility so the
-- hash/salt is generated with the same algorithm the app uses)
-- ---------------------------------------------------------------------
INSERT INTO categoria (nome) VALUES
 ('PC e componenti'), ('Periferiche'), ('Audio-Video'),
 ('Smartphone'), ('Gaming'), ('Domotica');
