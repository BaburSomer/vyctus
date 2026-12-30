/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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

	@ParameterizedTest
	@CsvSource({ "0, 80, GRAM", "0.004, 80, GRAM", "-1, 80, GRAM", "100, -1, GRAM", "100, 80, gram", "100, 80, WATER GLASS" })
	@Transactional
	void shouldRejectInvalidMealItem(String amount, String calories, String unit) {
		UUID mealOid = insertMeal("80");

		assertThatThrownBy(() -> insertMealItem(mealOid, amount, calories, unit))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldAcceptMealItemWithSmallestAmountAndNoCalories() {
		UUID mealOid = insertMeal("0");

		assertThatCode(() -> insertMealItem(mealOid, "0.01", "0", "WATER_GLASS")).doesNotThrowAnyException();
	}

	@Test
	@Transactional
	void shouldRejectMealWithNegativeTotalCalories() {
		assertThatThrownBy(() -> insertMeal("-1")).isInstanceOf(DataIntegrityViolationException.class);
	}

	@ParameterizedTest
	@CsvSource({ "0, 25", "-70, 25", "70, -1" })
	@Transactional
	void shouldRejectInvalidHealthMetric(String weight, String bmi) {
		assertThatThrownBy(() -> jdbcTemplate.update("""
				INSERT INTO diary.health_metrics(user_oid, measurement_time, weight, bmi, created_by, version)
				VALUES (?, now(), ?::numeric, ?::numeric, 'test', 0)
				""", UUID.randomUUID(), weight, bmi)).isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("violates check constraint");
	}

	@Test
	void shouldHavePreparationStateOfMealItemAsKeyColumn() {
		assertThat(jdbcTemplate.queryForObject("""
				SELECT data_type || '(' || character_maximum_length || ') ' || is_nullable
				FROM information_schema.columns
				WHERE table_schema = 'diary' AND table_name = 'meal_items' AND column_name = 'preparation_state'
				""", String.class)).isEqualTo("character varying(50) YES");
	}

	@Test
	@Transactional
	void shouldAcceptPreparationStateForFoodOnly() {
		UUID mealOid = insertMeal("80");

		assertThatCode(() -> insertMealItem(mealOid, "food_oid", "BOILED")).doesNotThrowAnyException();
		assertThatCode(() -> insertMealItem(mealOid, "recipe_oid", null)).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@CsvSource({ "food_oid, , chk_meal_items_preparation_state", "recipe_oid, RAW, chk_meal_items_preparation_state",
			"food_oid, raw, chk_meal_items_preparation_state_key" })
	@Transactional
	void shouldRejectInvalidPreparationStateOfMealItem(String reference, String preparationState, String constraint) {
		UUID mealOid = insertMeal("80");

		assertThatThrownBy(() -> insertMealItem(mealOid, reference, preparationState))
				.isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining('"' + constraint + '"');
	}

	private void insertMealItem(UUID mealOid, String reference, String preparationState) {
		jdbcTemplate.update("INSERT INTO diary.meal_items(meal_oid, " + reference + """
				, preparation_state, amount, calories, unit, created_by, version)
				VALUES (?, ?, ?, 100, 80, 'GRAM', 'test', 0)
				""", mealOid, UUID.randomUUID(), preparationState);
	}

	private UUID insertMeal(String totalCalories) {
		UUID oid = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO diary.meals(oid, user_oid, meal_type, meal_date, meal_time, total_calories, created_by, version)
				VALUES (?, ?, 'LUNCH', now(), now(), ?::numeric, 'test', 0)
				""", oid, UUID.randomUUID(), totalCalories);
		return oid;
	}

	private void insertMealItem(UUID mealOid, String amount, String calories, String unit) {
		jdbcTemplate.update("""
				INSERT INTO diary.meal_items(meal_oid, food_oid, preparation_state, amount, calories, unit, created_by, version)
				VALUES (?, ?, 'RAW', ?::numeric, ?::numeric, ?, 'test', 0)
				""", mealOid, UUID.randomUUID(), amount, calories, unit);
	}

}
