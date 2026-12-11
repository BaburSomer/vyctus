-- Fix the seed data of V12 (see docs/plans/33-localization-tdd-plan.md).

-- Translation keys must match the food category names (FRUITS, VEGETABLES, EGGS).
UPDATE localization.translations SET key = 'FRUITS'           WHERE key = 'FRUIT';
UPDATE localization.translations SET key = 'DESCR_FRUITS'     WHERE key = 'DESCR_FRUIT';
UPDATE localization.translations SET key = 'VEGETABLES'       WHERE key = 'VEGETABLE';
UPDATE localization.translations SET key = 'DESCR_VEGETABLES' WHERE key = 'DESCR_VEGETABLE';
UPDATE localization.translations SET key = 'EGGS'             WHERE key = 'EGG';
UPDATE localization.translations SET key = 'DESCR_EGGS'       WHERE key = 'DESCR_EGG';

-- Typos and wrong translations
UPDATE localization.translations SET translation = 'Boiled'
 WHERE key IN ('BOILED', 'DESCR_BOILED') AND locale_id = 'en';
UPDATE localization.translations SET translation = 'Olive oil, butter, sunflower oil'
 WHERE key = 'DESCR_OILS_FATS' AND locale_id = 'en';
UPDATE localization.translations SET translation = 'Gemüse'
 WHERE key = 'VEGETABLES' AND locale_id = 'de';
UPDATE localization.translations SET translation = 'Meyve'
 WHERE key = 'FRUITS' AND locale_id = 'tr';

-- Turkish is the fallback of every other locale (one level).
UPDATE localization.locales SET fallback_locale_id = 'tr' WHERE locale_id IN ('en', 'de');
