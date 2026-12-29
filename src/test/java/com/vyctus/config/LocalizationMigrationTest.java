/**
 * @Autor: 	 Babür Somer
 * @Date:	 11.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class LocalizationMigrationTest {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void shouldHaveLocaleIdAsPrimaryKeyOfLocales() {
		List<String> primaryKeyColumns = jdbcTemplate.queryForList("""
				SELECT kcu.column_name
				FROM information_schema.table_constraints tc
				JOIN information_schema.key_column_usage kcu
				  ON tc.constraint_schema = kcu.constraint_schema
				 AND tc.constraint_name = kcu.constraint_name
				WHERE tc.constraint_type = 'PRIMARY KEY'
				  AND tc.table_schema = 'localization'
				  AND tc.table_name = 'locales'
				""", String.class);

		assertThat(primaryKeyColumns).containsExactly("locale_id");
	}

	@Test
	void shouldHaveFallbackLocaleIdColumnInLocales() {
		assertThat(columnExists("localization", "locales", "fallback_locale_id")).isTrue();
	}

	@Test
	void shouldHaveLocaleIdColumnInTranslations() {
		assertThat(columnExists("localization", "translations", "locale_id")).isTrue();
	}

	@Test
	void shouldHaveLocaleIdColumnInUserPreferences() {
		assertThat(columnExists("auth", "user_preferences", "locale_id")).isTrue();
	}

	@Test
	void shouldNotHaveOldLocaleColumns() {
		assertThat(columnExists("localization", "locales", "locale")).isFalse();
		assertThat(columnExists("localization", "locales", "fallback_locale")).isFalse();
		assertThat(columnExists("localization", "translations", "locale")).isFalse();
		assertThat(columnExists("auth", "user_preferences", "locale")).isFalse();
	}

	@Test
	void shouldKeepFallbackLocaleForeignKeyOnLocaleId() {
		assertThat(foreignKeys("localization", "locales"))
				.contains("fallback_locale_id -> localization.locales.locale_id");
	}

	@Test
	void shouldKeepTranslationsForeignKeyToLocales() {
		assertThat(foreignKeys("localization", "translations"))
				.contains("locale_id -> localization.locales.locale_id");
	}

	@Test
	void shouldKeepUserPreferencesUniqueConstraintOnUserOidAndLocaleId() {
		List<String> uniqueColumns = jdbcTemplate.queryForList("""
				SELECT kcu.column_name
				FROM information_schema.table_constraints tc
				JOIN information_schema.key_column_usage kcu
				  ON tc.constraint_schema = kcu.constraint_schema
				 AND tc.constraint_name = kcu.constraint_name
				WHERE tc.constraint_type = 'UNIQUE'
				  AND tc.table_schema = 'auth'
				  AND tc.table_name = 'user_preferences'
				  AND tc.constraint_name = 'idx_user_preferences'
				ORDER BY kcu.ordinal_position
				""", String.class);

		assertThat(uniqueColumns).containsExactly("user_oid", "locale_id");
	}

	@Test
	void shouldKeepSeededLocalesAndTranslations() {
		Integer locales = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM localization.locales", Integer.class);
		Integer translations = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM localization.translations", Integer.class);

		assertThat(locales).isEqualTo(3);
		assertThat(translations).isEqualTo(246);
	}

	@Test
	void shouldNotHaveCrossSchemaForeignKeysInLocalizationAndAuth() {
		List<String> crossSchemaForeignKeys = jdbcTemplate.queryForList("""
				SELECT DISTINCT tc.table_schema || '.' || tc.table_name || ' -> ' || ccu.table_schema || '.' || ccu.table_name
				FROM information_schema.table_constraints tc
				JOIN information_schema.key_column_usage kcu
				  ON tc.constraint_schema = kcu.constraint_schema
				 AND tc.constraint_name = kcu.constraint_name
				JOIN information_schema.constraint_column_usage ccu
				  ON tc.constraint_schema = ccu.constraint_schema
				 AND tc.constraint_name = ccu.constraint_name
				WHERE tc.constraint_type = 'FOREIGN KEY'
				  AND tc.table_schema IN ('localization', 'auth')
				  AND ccu.table_schema <> tc.table_schema
				""", String.class);

		assertThat(crossSchemaForeignKeys).isEmpty();
	}

	@Test
	void shouldUseFoodCategoryNamesAsTranslationKeys() {
		for (String key : List.of("FRUITS", "VEGETABLES", "EGGS", "DESCR_FRUITS", "DESCR_VEGETABLES", "DESCR_EGGS")) {
			assertThat(countTranslations(key)).as("Translations for key '%s'", key).isEqualTo(3);
		}

		for (String key : List.of("FRUIT", "VEGETABLE", "EGG", "DESCR_FRUIT", "DESCR_VEGETABLE", "DESCR_EGG")) {
			assertThat(countTranslations(key)).as("Translations for key '%s'", key).isZero();
		}
	}

	@Test
	void shouldHaveTranslationsInAllLocalesForReferenceDataKeys() {
		List<String> missingTranslations = jdbcTemplate.queryForList("""
				WITH reference_keys AS (
				    SELECT name AS key FROM diary.meal_types
				    UNION SELECT description FROM diary.meal_types
				    UNION SELECT name FROM nutrition.unit_types
				    UNION SELECT description FROM nutrition.unit_types
				    UNION SELECT name FROM nutrition.units
				    UNION SELECT description FROM nutrition.units
				    UNION SELECT name FROM nutrition.preparation_states
				    UNION SELECT description FROM nutrition.preparation_states
				    UNION SELECT name FROM nutrition.food_categories
				    UNION SELECT description FROM nutrition.food_categories
				)
				SELECT rk.key || ' / ' || l.locale_id
				FROM reference_keys rk
				CROSS JOIN localization.locales l
				LEFT JOIN localization.translations t
				  ON t.key = rk.key
				 AND t.locale_id = l.locale_id
				WHERE rk.key IS NOT NULL
				  AND t.key IS NULL
				ORDER BY 1
				""", String.class);

		assertThat(missingTranslations).isEmpty();
	}

	@Test
	void shouldHaveCorrectedTranslationTexts() {
		assertThat(translation("BOILED", "en")).isEqualTo("Boiled");
		assertThat(translation("DESCR_BOILED", "en")).isEqualTo("Boiled");
		assertThat(translation("DESCR_OILS_FATS", "en")).isEqualTo("Olive oil, butter, sunflower oil");
		assertThat(translation("VEGETABLES", "de")).isEqualTo("Gemüse");
		assertThat(translation("FRUITS", "tr")).isEqualTo("Meyve");
	}

	@Test
	void shouldFixTyposInSeedTranslations() {
		assertThat(translation("FISH_SEAFOOD", "tr")).isEqualTo("Balık ve Deniz Mahsulleri");
		assertThat(translation("NUTS_SEEDS", "de")).isEqualTo("Nüsse und Samen");
	}

	@Test
	void shouldSetTurkishAsFallbackForEnglishAndGerman() {
		assertThat(fallbackLocaleOf("en")).isEqualTo("tr");
		assertThat(fallbackLocaleOf("de")).isEqualTo("tr");
		assertThat(fallbackLocaleOf("tr")).isNull();
	}

	private Integer countTranslations(String key) {
		return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM localization.translations WHERE key = ?", Integer.class, key);
	}

	private String translation(String key, String localeId) {
		List<String> texts = jdbcTemplate.queryForList(
				"SELECT translation FROM localization.translations WHERE key = ? AND locale_id = ?", String.class, key, localeId);

		return texts.isEmpty() ? null : texts.get(0);
	}

	private String fallbackLocaleOf(String localeId) {
		return jdbcTemplate.queryForObject("SELECT fallback_locale_id FROM localization.locales WHERE locale_id = ?", String.class, localeId);
	}

	private boolean columnExists(String schema, String table, String column) {
		Boolean exists = jdbcTemplate.queryForObject("""
				SELECT EXISTS (
				    SELECT 1
				    FROM information_schema.columns
				    WHERE table_schema = ?
				      AND table_name = ?
				      AND column_name = ?
				)
				""", Boolean.class, schema, table, column);

		return Boolean.TRUE.equals(exists);
	}

	private List<String> foreignKeys(String schema, String table) {
		return jdbcTemplate.queryForList("""
				SELECT kcu.column_name || ' -> ' || ccu.table_schema || '.' || ccu.table_name || '.' || ccu.column_name
				FROM information_schema.table_constraints tc
				JOIN information_schema.key_column_usage kcu
				  ON tc.constraint_schema = kcu.constraint_schema
				 AND tc.constraint_name = kcu.constraint_name
				JOIN information_schema.constraint_column_usage ccu
				  ON tc.constraint_schema = ccu.constraint_schema
				 AND tc.constraint_name = ccu.constraint_name
				WHERE tc.constraint_type = 'FOREIGN KEY'
				  AND tc.table_schema = ?
				  AND tc.table_name = ?
				""", String.class, schema, table);
	}

	@Test
	void shouldLimitTranslationKeyTo50Characters() {
		Integer length = jdbcTemplate.queryForObject("""
				SELECT character_maximum_length
				FROM information_schema.columns
				WHERE table_schema = 'localization' AND table_name = 'translations' AND column_name = 'key'
				""", Integer.class);

		assertThat(length).isEqualTo(50);
	}

	@Test
	@Transactional
	void shouldRejectTranslationKeyNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO localization.translations(key, locale_id, translation) VALUES ('second breakfast', 'en', 'Second')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}
}
