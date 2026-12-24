-- Unit conversion for NUTRITION (GitHub issue #42).
-- nutrition.units held dimensions (MASS, VOLUME, COUNT, SERVING), not units.
-- The dimensions move to nutrition.unit_types, nutrition.units gets real units with a factor
-- to the base unit of their type (GRAM for MASS, MILLILITER for VOLUME), and
-- nutrition.food_unit_conversions holds food-specific conversions (also density).
-- Unit and unit type names and descriptions are i18n keys: varchar(50), UPPER_SNAKE_CASE.

-- 1. Unit types (the former dimensions)
CREATE TABLE nutrition.unit_types (
    name        varchar(50) NOT NULL,
    description varchar(50),
    enabled     boolean     NOT NULL DEFAULT true,
    PRIMARY KEY (name),
    CONSTRAINT chk_unit_types_name_key        CHECK (name ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$'),
    CONSTRAINT chk_unit_types_description_key CHECK (description ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$')
);

INSERT INTO nutrition.unit_types(name, description) VALUES
    ('MASS',    'DESCR_MASS'),
    ('VOLUME',  'DESCR_VOLUME'),
    ('COUNT',   'DESCR_COUNT'),
    ('SERVING', 'DESCR_SERVING');

-- 2. Units: key columns to varchar(50), unit type and base factor
ALTER TABLE nutrition.food_nutrition_profiles DROP CONSTRAINT food_nutrition_profiles_fk1;

ALTER TABLE nutrition.units ALTER COLUMN name        TYPE varchar(50);
ALTER TABLE nutrition.units ALTER COLUMN description TYPE varchar(50);
ALTER TABLE nutrition.units ADD COLUMN unit_type      varchar(50);
ALTER TABLE nutrition.units ADD COLUMN to_base_factor decimal(12,6);

ALTER TABLE nutrition.food_nutrition_profiles ALTER COLUMN reference_unit TYPE varchar(50);
ALTER TABLE diary.meal_items                  ALTER COLUMN unit           TYPE varchar(50);

INSERT INTO nutrition.units(name, description, unit_type, to_base_factor) VALUES
    ('MILLIGRAM',   'DESCR_MILLIGRAM',   'MASS',    0.001),
    ('GRAM',        'DESCR_GRAM',        'MASS',    1),
    ('KILOGRAM',    'DESCR_KILOGRAM',    'MASS',    1000),
    ('MILLILITER',  'DESCR_MILLILITER',  'VOLUME',  1),
    ('LITER',       'DESCR_LITER',       'VOLUME',  1000),
    ('TEASPOON',    'DESCR_TEASPOON',    'VOLUME',  5),
    ('TABLESPOON',  'DESCR_TABLESPOON',  'VOLUME',  15),
    ('TEA_GLASS',   'DESCR_TEA_GLASS',   'VOLUME',  100),
    ('WATER_GLASS', 'DESCR_WATER_GLASS', 'VOLUME',  200),
    ('CUP',         'DESCR_CUP',         'VOLUME',  240),
    ('PIECE',       'DESCR_PIECE',       'COUNT',   NULL),
    ('SLICE',       'DESCR_SLICE',       'COUNT',   NULL),
    ('PORTION',     'DESCR_PORTION',     'SERVING', NULL),
    ('BOWL',        'DESCR_BOWL',        'SERVING', NULL),
    ('PLATE',       'DESCR_PLATE',       'SERVING', NULL);

-- Backfill references to the former dimension rows, then remove them
UPDATE nutrition.food_nutrition_profiles SET reference_unit = 'GRAM'       WHERE reference_unit = 'MASS';
UPDATE nutrition.food_nutrition_profiles SET reference_unit = 'MILLILITER' WHERE reference_unit = 'VOLUME';
UPDATE nutrition.food_nutrition_profiles SET reference_unit = 'PIECE'      WHERE reference_unit = 'COUNT';
UPDATE nutrition.food_nutrition_profiles SET reference_unit = 'PORTION'    WHERE reference_unit = 'SERVING';
UPDATE diary.meal_items SET unit = 'GRAM'       WHERE unit = 'MASS';
UPDATE diary.meal_items SET unit = 'MILLILITER' WHERE unit = 'VOLUME';
UPDATE diary.meal_items SET unit = 'PIECE'      WHERE unit = 'COUNT';
UPDATE diary.meal_items SET unit = 'PORTION'    WHERE unit = 'SERVING';

DELETE FROM nutrition.units WHERE name IN ('MASS', 'VOLUME', 'COUNT', 'SERVING');

ALTER TABLE nutrition.units ALTER COLUMN unit_type SET NOT NULL;
ALTER TABLE nutrition.units ADD CONSTRAINT units_fk1 FOREIGN KEY (unit_type) REFERENCES nutrition.unit_types(name);
ALTER TABLE nutrition.units ADD CONSTRAINT chk_units_name_key        CHECK (name ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
ALTER TABLE nutrition.units ADD CONSTRAINT chk_units_description_key CHECK (description ~ '^[A-Z][A-Z0-9]*(_[A-Z0-9]+)*$');
ALTER TABLE nutrition.units ADD CONSTRAINT chk_units_to_base_factor  CHECK (to_base_factor IS NULL OR to_base_factor > 0);

ALTER TABLE nutrition.food_nutrition_profiles ADD CONSTRAINT food_nutrition_profiles_fk1
    FOREIGN KEY (reference_unit) REFERENCES nutrition.units(name);

-- 3. Food-specific conversions: 1 unit of the food = amount base_unit (GRAM or MILLILITER).
--    Density is a MILLILITER -> GRAM (or GRAM -> MILLILITER) row.
CREATE TABLE nutrition.food_unit_conversions (
    food_oid          uuid          NOT NULL,
    preparation_state varchar(100)  NOT NULL,
    unit              varchar(50)   NOT NULL,
    amount            decimal(10,3) NOT NULL,
    base_unit         varchar(50)   NOT NULL,
    created           timestamp without time zone NOT NULL DEFAULT now(),
    created_by        varchar(50)   NOT NULL,
    updated           timestamp without time zone,
    updated_by        varchar(50),
    version           int           NOT NULL,
    PRIMARY KEY (food_oid, preparation_state, unit),
    CONSTRAINT food_unit_conversions_fk1 FOREIGN KEY (food_oid, preparation_state)
        REFERENCES nutrition.food_nutrition_profiles(food_oid, preparation_state),
    CONSTRAINT food_unit_conversions_fk2 FOREIGN KEY (unit)      REFERENCES nutrition.units(name),
    CONSTRAINT food_unit_conversions_fk3 FOREIGN KEY (base_unit) REFERENCES nutrition.units(name),
    CONSTRAINT chk_food_unit_conversions_amount    CHECK (amount > 0),
    CONSTRAINT chk_food_unit_conversions_base_unit CHECK (base_unit IN ('GRAM', 'MILLILITER')),
    CONSTRAINT chk_food_unit_conversions_units     CHECK (unit <> base_unit)
);

-- 4. Translations of the new unit keys
INSERT INTO localization.translations(key, locale_id, translation) VALUES
    ('MILLIGRAM',         'en', 'Milligram'),   ('MILLIGRAM',         'tr', 'Miligram'),       ('MILLIGRAM',         'de', 'Milligramm'),
    ('DESCR_MILLIGRAM',   'en', 'mg'),          ('DESCR_MILLIGRAM',   'tr', 'mg'),             ('DESCR_MILLIGRAM',   'de', 'mg'),
    ('GRAM',              'en', 'Gram'),        ('GRAM',              'tr', 'Gram'),           ('GRAM',              'de', 'Gramm'),
    ('DESCR_GRAM',        'en', 'g'),           ('DESCR_GRAM',        'tr', 'g'),              ('DESCR_GRAM',        'de', 'g'),
    ('KILOGRAM',          'en', 'Kilogram'),    ('KILOGRAM',          'tr', 'Kilogram'),       ('KILOGRAM',          'de', 'Kilogramm'),
    ('DESCR_KILOGRAM',    'en', 'kg'),          ('DESCR_KILOGRAM',    'tr', 'kg'),             ('DESCR_KILOGRAM',    'de', 'kg'),
    ('MILLILITER',        'en', 'Millilitre'),  ('MILLILITER',        'tr', 'Mililitre'),      ('MILLILITER',        'de', 'Milliliter'),
    ('DESCR_MILLILITER',  'en', 'ml'),          ('DESCR_MILLILITER',  'tr', 'ml'),             ('DESCR_MILLILITER',  'de', 'ml'),
    ('LITER',             'en', 'Litre'),       ('LITER',             'tr', 'Litre'),          ('LITER',             'de', 'Liter'),
    ('DESCR_LITER',       'en', 'l'),           ('DESCR_LITER',       'tr', 'l'),              ('DESCR_LITER',       'de', 'l'),
    ('TEASPOON',          'en', 'Teaspoon'),    ('TEASPOON',          'tr', 'Çay kaşığı'),     ('TEASPOON',          'de', 'Teelöffel'),
    ('DESCR_TEASPOON',    'en', 'tsp'),         ('DESCR_TEASPOON',    'tr', 'çk'),             ('DESCR_TEASPOON',    'de', 'TL'),
    ('TABLESPOON',        'en', 'Tablespoon'),  ('TABLESPOON',        'tr', 'Yemek kaşığı'),   ('TABLESPOON',        'de', 'Esslöffel'),
    ('DESCR_TABLESPOON',  'en', 'tbsp'),        ('DESCR_TABLESPOON',  'tr', 'yk'),             ('DESCR_TABLESPOON',  'de', 'EL'),
    ('TEA_GLASS',         'en', 'Tea glass'),   ('TEA_GLASS',         'tr', 'Çay bardağı'),    ('TEA_GLASS',         'de', 'Teeglas'),
    ('DESCR_TEA_GLASS',   'en', 'Tea glass (100 ml)'),   ('DESCR_TEA_GLASS',   'tr', 'Çay bardağı (100 ml)'), ('DESCR_TEA_GLASS',   'de', 'Teeglas (100 ml)'),
    ('WATER_GLASS',       'en', 'Water glass'), ('WATER_GLASS',       'tr', 'Su bardağı'),     ('WATER_GLASS',       'de', 'Wasserglas'),
    ('DESCR_WATER_GLASS', 'en', 'Water glass (200 ml)'), ('DESCR_WATER_GLASS', 'tr', 'Su bardağı (200 ml)'),  ('DESCR_WATER_GLASS', 'de', 'Wasserglas (200 ml)'),
    ('CUP',               'en', 'Cup'),         ('CUP',               'tr', 'Kupa'),           ('CUP',               'de', 'Tasse'),
    ('DESCR_CUP',         'en', 'Cup (240 ml)'),         ('DESCR_CUP',         'tr', 'Kupa (240 ml)'),        ('DESCR_CUP',         'de', 'Tasse (240 ml)'),
    ('PIECE',             'en', 'Piece'),       ('PIECE',             'tr', 'Adet'),           ('PIECE',             'de', 'Stück'),
    ('DESCR_PIECE',       'en', 'Piece'),       ('DESCR_PIECE',       'tr', 'Adet'),           ('DESCR_PIECE',       'de', 'Stück'),
    ('SLICE',             'en', 'Slice'),       ('SLICE',             'tr', 'Dilim'),          ('SLICE',             'de', 'Scheibe'),
    ('DESCR_SLICE',       'en', 'Slice'),       ('DESCR_SLICE',       'tr', 'Dilim'),          ('DESCR_SLICE',       'de', 'Scheibe'),
    ('PORTION',           'en', 'Portion'),     ('PORTION',           'tr', 'Porsiyon'),       ('PORTION',           'de', 'Portion'),
    ('DESCR_PORTION',     'en', 'Portion'),     ('DESCR_PORTION',     'tr', 'Porsiyon'),       ('DESCR_PORTION',     'de', 'Portion'),
    ('BOWL',              'en', 'Bowl'),        ('BOWL',              'tr', 'Kase'),           ('BOWL',              'de', 'Schüssel'),
    ('DESCR_BOWL',        'en', 'Bowl'),        ('DESCR_BOWL',        'tr', 'Kase'),           ('DESCR_BOWL',        'de', 'Schüssel'),
    ('PLATE',             'en', 'Plate'),       ('PLATE',             'tr', 'Tabak'),          ('PLATE',             'de', 'Teller'),
    ('DESCR_PLATE',       'en', 'Plate'),       ('DESCR_PLATE',       'tr', 'Tabak'),          ('DESCR_PLATE',       'de', 'Teller');
