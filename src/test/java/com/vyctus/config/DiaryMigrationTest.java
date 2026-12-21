/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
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
class DiaryMigrationTest {

	private static final String FOREIGN_KEYS_QUERY = """
			SELECT DISTINCT tc.table_schema || '.' || tc.table_name || ' -> ' || ccu.table_schema || '.' || ccu.table_name
			FROM information_schema.table_constraints tc
			JOIN information_schema.key_column_usage kcu
			  ON tc.constraint_schema = kcu.constraint_schema
			 AND tc.constraint_name = kcu.constraint_name
			 AND tc.table_name = kcu.table_name
			JOIN information_schema.constraint_column_usage ccu
			  ON tc.constraint_schema = ccu.constraint_schema
			 AND tc.constraint_name = ccu.constraint_name
			WHERE tc.constraint_type = 'FOREIGN KEY'
			""";

	private static final String HEALTH_METRICS_UNIQUE_COLUMNS_QUERY = """
			SELECT string_agg(a.attname, ',' ORDER BY a.attname)
			FROM pg_index i
			JOIN pg_class c ON c.oid = i.indrelid
			JOIN pg_namespace n ON n.oid = c.relnamespace
			JOIN pg_attribute a ON a.attrelid = c.oid AND a.attnum = ANY(i.indkey)
			WHERE n.nspname = 'diary'
			  AND c.relname = 'health_metrics'
			  AND i.indisunique
			GROUP BY i.indexrelid
			""";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void shouldNotHaveCrossSchemaForeignKeysInAnyModule() {
		List<String> crossSchemaForeignKeys = jdbcTemplate.queryForList(FOREIGN_KEYS_QUERY + """
				  AND tc.table_schema IN ('auth', 'diary', 'localization', 'nutrition', 'recipe')
				  AND ccu.table_schema <> tc.table_schema
				""", String.class);

		assertThat(crossSchemaForeignKeys).isEmpty();
	}

	@Test
	void shouldKeepForeignKeysInsideDiary() {
		List<String> diaryForeignKeys = jdbcTemplate.queryForList(FOREIGN_KEYS_QUERY + """
				  AND tc.table_schema = 'diary'
				  AND ccu.table_schema = 'diary'
				""", String.class);

		assertThat(diaryForeignKeys).containsExactlyInAnyOrder(
				"diary.meals -> diary.meal_types",
				"diary.meal_items -> diary.meals");
	}

	@Test
	void shouldNotHaveUniqueConstraintOnMeasurementTimeAlone() {
		List<String> uniqueColumnSets = jdbcTemplate.queryForList(HEALTH_METRICS_UNIQUE_COLUMNS_QUERY, String.class);

		assertThat(uniqueColumnSets).doesNotContain("measurement_time");
	}

	@Test
	void shouldKeepUniqueIndexOnUserOidAndMeasurementTime() {
		List<String> uniqueColumnSets = jdbcTemplate.queryForList(HEALTH_METRICS_UNIQUE_COLUMNS_QUERY, String.class);

		assertThat(uniqueColumnSets).contains("measurement_time,user_oid");
	}

	@Test
	void shouldLimitMealTypeKeyColumnsTo50Characters() {
		List<String> columns = jdbcTemplate.queryForList("""
				SELECT table_name || '.' || column_name || ' ' || data_type || '(' || character_maximum_length || ')'
				FROM information_schema.columns
				WHERE table_schema = 'diary'
				  AND ((table_name = 'meal_types' AND column_name IN ('name', 'description'))
				    OR (table_name = 'meals' AND column_name = 'meal_type'))
				""", String.class);

		assertThat(columns).containsExactlyInAnyOrder(
				"meal_types.name character varying(50)",
				"meal_types.description character varying(50)",
				"meals.meal_type character varying(50)");
	}

	@Test
	@Transactional
	void shouldRejectMealTypeNameNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO diary.meal_types(name, description) VALUES ('second breakfast', 'DESCR_SECOND_BREAKFAST')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectMealTypeDescriptionNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO diary.meal_types(name, description) VALUES ('SECOND_BREAKFAST', 'Second-Breakfast')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

}
