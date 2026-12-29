-- Typos in the seed data of V12 (GitHub issue #71).
UPDATE localization.translations SET translation = 'Balık ve Deniz Mahsulleri'
 WHERE key = 'FISH_SEAFOOD' AND locale_id = 'tr';
UPDATE localization.translations SET translation = 'Nüsse und Samen'
 WHERE key = 'NUTS_SEEDS' AND locale_id = 'de';
