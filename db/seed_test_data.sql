-- =====================================================================
-- IRON - TEST DATA ONLY (local development). Run AFTER iron_schema.sql.
-- Re-running iron_schema.sql wipes everything, then run this again.
--
-- Test accounts (local test values, not real credentials):
--   ADMIN   email: admin@iron.test    password: WpcOnYIq0H!7
--   UTENTE  email: utente@iron.test   password: aFryeqY4cs!7
-- =====================================================================
USE iron;

INSERT INTO utente (username, email, password_hash, password_salt, nome, cognome, is_admin)
VALUES ('admin', 'admin@iron.test', 'a3dcdc9b87c6db748705e468d813fb6aafd65b2a8cc6498285f5d87b419843946e5595615bb5e113064a38edd1dc1035b651a88bc6ce843f4fe05db3fc762fec', '57efed4b94d442e8d2914c7359b98235', 'Admin', 'Iron', TRUE);

INSERT INTO utente (username, email, password_hash, password_salt, nome, cognome, is_admin)
VALUES ('mario', 'utente@iron.test', 'fc5e79e817d584cf7840f782214f9a8ea0a54795c4646fae9dc2cff21a7a3eddc67fb60d2664a0f52aaf358df4729e6ccf14ebe07062ac33162168c962c1529f', '050760db8a73e0c74f0b6282b8604dc8', 'Mario', 'Rossi', FALSE);

INSERT INTO prodotto (id_categoria, nome, descrizione, prezzo, iva, disponibilita) VALUES
 (1, 'Scheda video RTX 4070 12GB',      'GPU NVIDIA GeForce RTX 4070, 12GB GDDR6X', 549.00, 22.00, 10),
 (1, 'Processore Ryzen 7 7800X3D',      'CPU AMD AM5, 8 core / 16 thread',          369.00, 22.00,  5),
 (1, 'SSD NVMe 2TB PCIe 4.0',           'M.2 2280, fino a 7000 MB/s',               129.90, 22.00, 25),
 (2, 'Tastiera meccanica TKL',          'Switch red, layout italiano, RGB',          79.90, 22.00, 15),
 (2, 'Mouse gaming wireless 26K DPI',   'Sensore ottico, 63 g',                      59.90, 22.00,  0),
 (5, 'Cuffie gaming 7.1',               'Surround virtuale, microfono removibile',   69.00, 22.00,  8);
