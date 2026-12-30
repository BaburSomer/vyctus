/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.MigrationVersion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class RecipeMigrationTest {

	private static final String DATABASE = "recipe_rows_check";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private Flyway flyway;

	@Autowired
	private PostgreSQLContainer postgres;

	@Test
	void shouldHaveRecipeColumns() {
		assertThat(columnsOf("recipes")).containsExactlyInAnyOrder(
				"oid uuid NO",
				"name character varying(100) NO",
				"description text YES",
				"instructions text YES",
				"servings integer NO",
				"yield_amount numeric(7,2) YES",
				"yield_unit character varying(50) YES",
				"recipe_source character varying(255) YES",
				"enabled boolean NO",
				"created timestamp without time zone NO",
				"created_by character varying(50) NO",
				"updated timestamp without time zone YES",
				"updated_by character varying(50) YES",
				"version integer NO");
	}

	@Test
	void shouldHaveRecipeIngredientColumns() {
		assertThat(columnsOf("recipe_ingredients")).containsExactlyInAnyOrder(
				"oid uuid NO",
				"recipe_oid uuid NO",
				"position integer NO",
				"food_oid uuid NO",
				"preparation_state character varying(50) NO",
				"unit character varying(50) NO",
				"amount numeric(7,2) NO",
				"created timestamp without time zone NO",
				"created_by character varying(50) NO",
				"updated timestamp without time zone YES",
				"updated_by character varying(50) YES",
				"version integer NO");
	}

	@Test
	void shouldHaveOnlyForeignKeysInsideRecipe() {
		List<String> foreignKeys = jdbcTemplate.queryForList("""
				SELECT DISTINCT tc.table_schema || '.' || tc.table_name || '.' || kcu.column_name
				       || ' -> ' || ccu.table_schema || '.' || ccu.table_name
				FROM information_schema.table_constraints tc
				JOIN information_schema.key_column_usage kcu
				  ON tc.constraint_schema = kcu.constraint_schema
				 AND tc.constraint_name = kcu.constraint_name
				 AND tc.table_name = kcu.table_name
				JOIN information_schema.constraint_column_usage ccu
				  ON tc.constraint_schema = ccu.constraint_schema
				 AND tc.constraint_name = ccu.constraint_name
				WHERE tc.constraint_type = 'FOREIGN KEY' AND tc.table_schema = 'recipe'
				""", String.class);

		assertThat(foreignKeys).containsExactly("recipe.recipe_ingredients.recipe_oid -> recipe.recipes");
	}

	@Test
	@Transactional
	void shouldAcceptSameFoodTwiceInRecipe() {
		UUID recipeOid = insertRecipe("4", "1200", "GRAM");
		UUID foodOid = UUID.randomUUID();
		insertIngredient(recipeOid, foodOid, "0", "RAW", "GRAM", "0.01");

		assertThatCode(() -> insertIngredient(recipeOid, foodOid, "1", "RAW", "GRAM", "20"))
				.doesNotThrowAnyException();
	}

	@Test
	@Transactional
	void shouldAcceptRecipeWithoutYieldAndEnableIt() {
		UUID recipeOid = insertRecipe("1", null, null);

		assertThat(jdbcTemplate.queryForObject("SELECT enabled FROM recipe.recipes WHERE oid = ?", Boolean.class,
				recipeOid)).isTrue();
	}

	@ParameterizedTest
	@CsvSource({ "0, 1200, GRAM", "-1, 1200, GRAM", "4, 0, GRAM", "4, 0.004, GRAM", "4, -1, GRAM", "4, , GRAM", "4, 1200,",
			"4, 1200, gram", "4, 4, PORTION" })
	@Transactional
	void shouldRejectInvalidRecipe(String servings, String yieldAmount, String yieldUnit) {
		assertThatThrownBy(() -> insertRecipe(servings, yieldAmount, yieldUnit))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("violates check constraint");
	}

	@ParameterizedTest
	@CsvSource({ "0, RAW, GRAM, 0", "0, RAW, GRAM, 0.004", "0, RAW, GRAM, -1", "0, Raw, GRAM, 100",
			"0, RAW, WATER GLASS, 100", "-1, RAW, GRAM, 100" })
	@Transactional
	void shouldRejectInvalidIngredient(String position, String preparationState, String unit, String amount) {
		UUID recipeOid = insertRecipe("4", "1200", "GRAM");

		assertThatThrownBy(
				() -> insertIngredient(recipeOid, UUID.randomUUID(), position, preparationState, unit, amount))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("violates check constraint");
	}

	/** The uuid of a unit cannot be translated into its name: V38 must stop instead of losing it. */
	@Test
	void shouldStopWhenRecipesWithUnitOidExist() {
		jdbcTemplate.execute("CREATE DATABASE " + DATABASE);
		SingleConnectionDataSource connection = new SingleConnectionDataSource(
				postgres.getJdbcUrl().replace("/" + postgres.getDatabaseName(), "/" + DATABASE), postgres.getUsername(),
				postgres.getPassword(), true);
		try {
			Flyway.configure().configuration(flyway.getConfiguration()).dataSource(connection)
					.target(MigrationVersion.fromVersion("37")).load().migrate();
			new JdbcTemplate(connection).update("""
					INSERT INTO recipe.recipes(name, servings, yield_amount, yield_unit_oid, created_by, version)
					VALUES ('Lentil soup', 4, 1200, gen_random_uuid(), 'test', 0)
					""");

			assertThatThrownBy(() -> Flyway.configure().configuration(flyway.getConfiguration()).dataSource(connection)
					.target(MigrationVersion.fromVersion("38")).load().migrate())
					.isInstanceOf(FlywayException.class)
					.hasMessageContaining("recipe.recipes");
			assertThat(new JdbcTemplate(connection)
					.queryForObject("SELECT count(yield_unit_oid) FROM recipe.recipes", Integer.class)).isEqualTo(1);
		} finally {
			connection.destroy();
			jdbcTemplate.execute("DROP DATABASE " + DATABASE + " WITH (FORCE)");
		}
	}

	private List<String> columnsOf(String table) {
		return jdbcTemplate.queryForList("""
				SELECT column_name || ' ' || data_type
				       || CASE WHEN data_type = 'character varying' THEN '(' || character_maximum_length || ')'
				               WHEN data_type = 'numeric' THEN '(' || numeric_precision || ',' || numeric_scale || ')'
				               ELSE '' END
				       || ' ' || is_nullable
				FROM information_schema.columns
				WHERE table_schema = 'recipe' AND table_name = ?
				""", String.class, table);
	}

	private UUID insertRecipe(String servings, String yieldAmount, String yieldUnit) {
		UUID oid = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO recipe.recipes(oid, name, servings, yield_amount, yield_unit, created_by, version)
				VALUES (?, ?, ?::int, ?::numeric, ?, 'test', 0)
				""", oid, "Recipe " + oid, servings, yieldAmount, yieldUnit);
		return oid;
	}

	private void insertIngredient(UUID recipeOid, UUID foodOid, String position, String preparationState, String unit,
			String amount) {
		jdbcTemplate.update("""
				INSERT INTO recipe.recipe_ingredients(recipe_oid, food_oid, position, preparation_state, unit, amount,
				                                      created_by, version)
				VALUES (?, ?, ?::int, ?, ?, ?::numeric, 'test', 0)
				""", recipeOid, foodOid, position, preparationState, unit, amount);
	}
}
