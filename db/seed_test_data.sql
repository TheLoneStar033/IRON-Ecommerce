-- =====================================================================
-- IRON - TEST DATA ONLY (local development). Run AFTER iron_schema.sql.
-- Re-running iron_schema.sql wipes everything, then run this again.
--
-- Test accounts (local test values, not real credentials):
--   ADMIN   email: admin@iron.test    password: WpcOnYIq0H!7
--   UTENTE  email: utente@iron.test   password: aFryeqY4cs!7
-- =====================================================================
USE iron;

INSERT INTO utente (username, email, password_hash, nome, cognome, is_admin)
VALUES ('admin', 'admin@iron.test', 'a2ef5e8e0d509181eb5a58c44494555a44bc2db13d71b862e86b6d8400ec0c64', 'Admin', 'Iron', TRUE);

INSERT INTO utente (username, email, password_hash, nome, cognome, is_admin)
VALUES ('mario', 'utente@iron.test', '95993ec15524247d620ca037c49cea0058c3215fafc8412d51756802d94e734f', 'Mario', 'Rossi', FALSE);

INSERT INTO prodotto (id_categoria, nome, descrizione, prezzo, iva, disponibilita) VALUES
 (1, 'Scheda video RTX 4070 12GB',      'GPU NVIDIA GeForce RTX 4070, 12GB GDDR6X', 549.00, 22.00, 10),
 (1, 'Processore Ryzen 7 7800X3D',      'CPU AMD AM5, 8 core / 16 thread',          369.00, 22.00,  5),
 (1, 'SSD NVMe 2TB PCIe 4.0',           'M.2 2280, fino a 7000 MB/s',               129.90, 22.00, 25),
 (2, 'Tastiera meccanica TKL',          'Switch red, layout italiano, RGB',          79.90, 22.00, 15),
 (2, 'Mouse gaming wireless 26K DPI',   'Sensore ottico, 63 g',                      59.90, 22.00,  0),
 (5, 'Cuffie gaming 7.1',               'Surround virtuale, microfono removibile',   69.00, 22.00,  8);
