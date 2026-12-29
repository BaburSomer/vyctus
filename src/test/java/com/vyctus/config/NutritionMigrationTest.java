/**
 * @Autor: 	 Babür Somer
 * @Date:	 23.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class NutritionMigrationTest {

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

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void shouldSeedUnitTypesWithTheFormerDimensions() {
		List<String> unitTypes = jdbcTemplate.queryForList(
				"SELECT name || ' ' || description FROM nutrition.unit_types WHERE enabled", String.class);

		assertThat(unitTypes).containsExactlyInAnyOrder(
				"MASS DESCR_MASS",
				"VOLUME DESCR_VOLUME",
				"COUNT DESCR_COUNT",
				"SERVING DESCR_SERVING");
	}

	@Test
	void shouldSeedUnitsWithUnitTypeAndBaseFactor() {
		List<String> units = jdbcTemplate.queryForList("""
				SELECT name || ' ' || description || ' ' || unit_type || ' ' || coalesce(trim_scale(to_base_factor)::text, '-')
				FROM nutrition.units
				WHERE enabled
				""", String.class);

		assertThat(units).containsExactlyInAnyOrder(
				"MILLIGRAM DESCR_MILLIGRAM MASS 0.001",
				"GRAM DESCR_GRAM MASS 1",
				"KILOGRAM DESCR_KILOGRAM MASS 1000",
				"MILLILITER DESCR_MILLILITER VOLUME 1",
				"LITER DESCR_LITER VOLUME 1000",
				"TEASPOON DESCR_TEASPOON VOLUME 5",
				"TABLESPOON DESCR_TABLESPOON VOLUME 15",
				"TEA_GLASS DESCR_TEA_GLASS VOLUME 100",
				"WATER_GLASS DESCR_WATER_GLASS VOLUME 200",
				"CUP DESCR_CUP VOLUME 240",
				"PIECE DESCR_PIECE COUNT -",
				"SLICE DESCR_SLICE COUNT -",
				"PORTION DESCR_PORTION SERVING -",
				"BOWL DESCR_BOWL SERVING -",
				"PLATE DESCR_PLATE SERVING -");
	}

	@Test
	void shouldLimitUnitKeyColumnsTo50Characters() {
		List<String> columns = jdbcTemplate.queryForList("""
				SELECT table_schema || '.' || table_name || '.' || column_name || ' ' || data_type || '(' || character_maximum_length || ')'
				FROM information_schema.columns
				WHERE (table_schema = 'nutrition' AND table_name = 'unit_types' AND column_name IN ('name', 'description'))
				   OR (table_schema = 'nutrition' AND table_name = 'units' AND column_name IN ('name', 'description', 'unit_type'))
				   OR (table_schema = 'nutrition' AND table_name = 'food_nutrition_profiles' AND column_name = 'reference_unit')
				   OR (table_schema = 'nutrition' AND table_name = 'food_unit_conversions' AND column_name IN ('unit', 'base_unit'))
				   OR (table_schema = 'diary' AND table_name = 'meal_items' AND column_name = 'unit')
				""", String.class);

		assertThat(columns).containsExactlyInAnyOrder(
				"nutrition.unit_types.name character varying(50)",
				"nutrition.unit_types.description character varying(50)",
				"nutrition.units.name character varying(50)",
				"nutrition.units.description character varying(50)",
				"nutrition.units.unit_type character varying(50)",
				"nutrition.food_nutrition_profiles.reference_unit character varying(50)",
				"nutrition.food_unit_conversions.unit character varying(50)",
				"nutrition.food_unit_conversions.base_unit character varying(50)",
				"diary.meal_items.unit character varying(50)");
	}

	@Test
	void shouldCreateFoodUnitConversionsTable() {
		List<String> columns = jdbcTemplate.queryForList("""
				SELECT column_name || ' ' || data_type || ' ' || is_nullable
				FROM information_schema.columns
				WHERE table_schema = 'nutrition' AND table_name = 'food_unit_conversions'
				""", String.class);

		assertThat(columns).containsExactlyInAnyOrder(
				"food_oid uuid NO",
				"preparation_state character varying NO",
				"unit character varying NO",
				"amount numeric NO",
				"base_unit character varying NO",
				"created timestamp without time zone NO",
				"created_by character varying NO",
				"updated timestamp without time zone YES",
				"updated_by character varying YES",
				"version integer NO");
	}

	@Test
	void shouldKeepForeignKeysInsideNutrition() {
		List<String> nutritionForeignKeys = jdbcTemplate.queryForList(FOREIGN_KEYS_QUERY + """
				  AND tc.table_schema = 'nutrition'
				""", String.class);

		assertThat(nutritionForeignKeys).containsExactlyInAnyOrder(
				"nutrition.foods -> nutrition.food_categories",
				"nutrition.food_nutrition_profiles -> nutrition.foods",
				"nutrition.food_nutrition_profiles -> nutrition.preparation_states",
				"nutrition.food_nutrition_profiles -> nutrition.units",
				"nutrition.units -> nutrition.unit_types",
				"nutrition.food_unit_conversions -> nutrition.food_nutrition_profiles",
				"nutrition.food_unit_conversions -> nutrition.units");
	}

	@Test
	@Transactional
	void shouldRejectUnitNameNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.units(name, description, unit_type, to_base_factor) VALUES ('ounce', 'DESCR_OUNCE', 'MASS', 28.35)"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectUnitDescriptionNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.units(name, description, unit_type, to_base_factor) VALUES ('OUNCE', 'Ounce', 'MASS', 28.35)"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectUnitTypeNameNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.unit_types(name, description) VALUES ('Energy', 'DESCR_ENERGY')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectUnitWithUnknownUnitType() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.units(name, description, unit_type) VALUES ('KILOJOULE', 'DESCR_KILOJOULE', 'ENERGY')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectUnitWithNonPositiveBaseFactor() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.units(name, description, unit_type, to_base_factor) VALUES ('OUNCE', 'DESCR_OUNCE', 'MASS', 0)"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldStoreFoodSpecificConversion() {
		UUID foodOid = insertFoodWithRawProfile();

		jdbcTemplate.update("""
				INSERT INTO nutrition.food_unit_conversions(food_oid, preparation_state, unit, amount, base_unit, created_by, version)
				VALUES (?, 'RAW', 'PIECE', 50, 'GRAM', 'test', 0)
				""", foodOid);

		Integer conversions = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM nutrition.food_unit_conversions WHERE food_oid = ?", Integer.class, foodOid);
		assertThat(conversions).isEqualTo(1);
	}

	@Test
	@Transactional
	void shouldStoreDensityAsMilliliterToGramConversion() {
		UUID foodOid = insertFoodWithRawProfile();

		jdbcTemplate.update("""
				INSERT INTO nutrition.food_unit_conversions(food_oid, preparation_state, unit, amount, base_unit, created_by, version)
				VALUES (?, 'RAW', 'MILLILITER', 0.91, 'GRAM', 'test', 0)
				""", foodOid);

		Integer conversions = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM nutrition.food_unit_conversions WHERE food_oid = ?", Integer.class, foodOid);
		assertThat(conversions).isEqualTo(1);
	}

	@Test
	@Transactional
	void shouldRejectFoodConversionWithBaseUnitOtherThanGramOrMilliliter() {
		UUID foodOid = insertFoodWithRawProfile();

		assertThatThrownBy(() -> insertConversion(foodOid, "RAW", "PIECE", "0.05", "KILOGRAM"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectFoodConversionToTheSameUnit() {
		UUID foodOid = insertFoodWithRawProfile();

		assertThatThrownBy(() -> insertConversion(foodOid, "RAW", "GRAM", "1", "GRAM"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectFoodConversionWithNonPositiveAmount() {
		UUID foodOid = insertFoodWithRawProfile();

		assertThatThrownBy(() -> insertConversion(foodOid, "RAW", "PIECE", "0", "GRAM"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectFoodConversionWithoutNutritionProfile() {
		UUID foodOid = insertFoodWithRawProfile();

		assertThatThrownBy(() -> insertConversion(foodOid, "BOILED", "PIECE", "50", "GRAM"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectFoodConversionWithUnknownUnit() {
		UUID foodOid = insertFoodWithRawProfile();

		assertThatThrownBy(() -> insertConversion(foodOid, "RAW", "HANDFUL", "30", "GRAM"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldLimitFoodCategoryAndPreparationStateKeysTo50Characters() {
		List<String> columns = jdbcTemplate.queryForList("""
				SELECT table_name || '.' || column_name || ' ' || data_type || '(' || character_maximum_length || ')'
				FROM information_schema.columns
				WHERE table_schema = 'nutrition'
				  AND ((table_name IN ('food_categories', 'preparation_states') AND column_name IN ('name', 'description'))
				    OR (table_name = 'foods' AND column_name = 'food_category')
				    OR (table_name IN ('food_nutrition_profiles', 'food_unit_conversions') AND column_name = 'preparation_state'))
				""", String.class);

		assertThat(columns).containsExactlyInAnyOrder(
				"food_categories.name character varying(50)",
				"food_categories.description character varying(50)",
				"preparation_states.name character varying(50)",
				"preparation_states.description character varying(50)",
				"foods.food_category character varying(50)",
				"food_nutrition_profiles.preparation_state character varying(50)",
				"food_unit_conversions.preparation_state character varying(50)");
	}

	@Test
	@Transactional
	void shouldRejectFoodCategoryNameNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.food_categories(name, description) VALUES ('Sweets', 'DESCR_SWEETS')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectFoodCategoryDescriptionNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.food_categories(name, description) VALUES ('SWEETS', 'Cakes, cookies')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectPreparationStateNameNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.preparation_states(name, description) VALUES ('steamed', 'DESCR_STEAMED')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	@Transactional
	void shouldRejectPreparationStateDescriptionNotInUpperSnakeCase() {
		assertThatThrownBy(() -> jdbcTemplate.update(
				"INSERT INTO nutrition.preparation_states(name, description) VALUES ('STEAMED', 'Steamed')"))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldAddEnabledAndAlternateNameToFoods() {
		List<String> columns = jdbcTemplate.queryForList("""
				SELECT column_name || ' ' || data_type || ' ' || coalesce(character_maximum_length::text, '-') || ' '
				       || is_nullable || ' ' || coalesce(column_default, '-')
				FROM information_schema.columns
				WHERE table_schema = 'nutrition' AND table_name = 'foods' AND column_name IN ('enabled', 'alternate_name')
				""", String.class);

		assertThat(columns).containsExactlyInAnyOrder(
				"enabled boolean - NO true",
				"alternate_name character varying 100 YES -");
	}

	@Test
	@Transactional
	void shouldEnableNewFoodsByDefault() {
		UUID foodOid = insertFoodWithRawProfile();

		Boolean enabled = jdbcTemplate.queryForObject(
				"SELECT enabled FROM nutrition.foods WHERE oid = ?", Boolean.class, foodOid);
		assertThat(enabled).isTrue();
	}

	@ParameterizedTest
	@ValueSource(strings = { "0", "0.004", "-1" })
	@Transactional
	void shouldRejectNutritionProfileWithNonPositiveReferenceAmount(String referenceAmount) {
		UUID foodOid = insertFoodWithRawProfile();

		assertThatThrownBy(() -> jdbcTemplate.update(
				"UPDATE nutrition.food_nutrition_profiles SET reference_amount = ?::numeric WHERE food_oid = ?",
				referenceAmount, foodOid)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@ParameterizedTest
	@ValueSource(strings = { "calories", "proteins", "carbs", "fat", "fiber" })
	@Transactional
	void shouldRejectNutritionProfileWithNegativeNutrient(String column) {
		UUID foodOid = insertFoodWithRawProfile();

		assertThatThrownBy(() -> jdbcTemplate.update(
				"UPDATE nutrition.food_nutrition_profiles SET " + column + " = -1 WHERE food_oid = ?", foodOid))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private UUID insertFoodWithRawProfile() {
		UUID foodOid = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO nutrition.foods(oid, food_category, name, created_by, version)
				VALUES (?, 'EGGS', 'TEST_EGG', 'test', 0)
				""", foodOid);
		jdbcTemplate.update("""
				INSERT INTO nutrition.food_nutrition_profiles(food_oid, preparation_state, reference_amount, reference_unit,
				                                              calories, created, created_by, version)
				VALUES (?, 'RAW', 100, 'GRAM', 143, now(), 'test', 0)
				""", foodOid);
		return foodOid;
	}

	private void insertConversion(UUID foodOid, String preparationState, String unit, String amount, String baseUnit) {
		jdbcTemplate.update("""
				INSERT INTO nutrition.food_unit_conversions(food_oid, preparation_state, unit, amount, base_unit, created_by, version)
				VALUES (?, ?, ?, ?::numeric, ?, 'test', 0)
				""", foodOid, preparationState, unit, amount, baseUnit);
	}

}
