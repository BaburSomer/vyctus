/**
 * @Autor: 	 Babür Somer
 * @Date:	 11.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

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
		assertThat(translations).isEqualTo(156);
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
}
