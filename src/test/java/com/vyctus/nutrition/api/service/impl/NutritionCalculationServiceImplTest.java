/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.exception.MissingNutritionProfileException;
import com.vyctus.nutrition.api.exception.UnconvertibleUnitException;
import com.vyctus.nutrition.api.exception.UnknownFoodException;
import com.vyctus.nutrition.api.model.NutritionValuesDTO;
import com.vyctus.nutrition.internal.entity.Food;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfileId;
import com.vyctus.nutrition.internal.entity.FoodUnitConversion;
import com.vyctus.nutrition.internal.entity.FoodUnitConversionId;
import com.vyctus.nutrition.internal.entity.Unit;
import com.vyctus.nutrition.internal.repository.FoodRepository;
import com.vyctus.nutrition.internal.repository.FoodUnitConversionRepository;
import com.vyctus.nutrition.internal.repository.UnitRepository;

@ExtendWith(MockitoExtension.class)
class NutritionCalculationServiceImplTest {

	private static final UUID FOOD_OID = UUID.randomUUID();

	/** Seed units of V28 that the tests use. */
	private static final Map<String, Unit> UNITS = Map.of(
			"MILLIGRAM",  unit("MILLIGRAM", "MASS", "0.001"),
			"GRAM",       unit("GRAM", "MASS", "1"),
			"KILOGRAM",   unit("KILOGRAM", "MASS", "1000"),
			"MILLILITER", unit("MILLILITER", "VOLUME", "1"),
			"LITER",      unit("LITER", "VOLUME", "1000"),
			"TEASPOON",   unit("TEASPOON", "VOLUME", "5"),
			"TABLESPOON", unit("TABLESPOON", "VOLUME", "15"),
			"CUP",        unit("CUP", "VOLUME", "240"),
			"PIECE",      unit("PIECE", "COUNT", null),
			"PORTION",    unit("PORTION", "SERVING", null));

	@Mock
	private FoodRepository foodRepo;

	@Mock
	private UnitRepository unitRepo;

	@Mock
	private FoodUnitConversionRepository conversionRepo;

	@InjectMocks
	private NutritionCalculationServiceImpl service;

	@Test
	void shouldReturnSameAmountForSameUnit() {
		givenUnits();

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("2.5"), "CUP", "CUP")).isEqualByComparingTo("2.5");
		verifyNoInteractions(conversionRepo);
	}

	@ParameterizedTest
	@CsvSource({ "HANDFUL, HANDFUL, HANDFUL", ", GRAM, null", "GRAM, , null", ", , null" })
	void shouldThrowInvalidUnitForUnknownEqualUnitsAndMissingUnits(String from, String to, String invalid) {
		givenUnits();

		assertThatThrownBy(() -> service.convert(FOOD_OID, "RAW", BigDecimal.ONE, from, to))
				.isInstanceOf(InvalidUnitException.class).hasMessage("Invalid unit: " + invalid);
	}

	@ParameterizedTest
	@CsvSource({ ", GRAM, missing", ", KILOGRAM, missing", "-1, GRAM, too small", "-1, KILOGRAM, too small" })
	void shouldRejectMissingAndNegativeAmount(BigDecimal amount, String toUnit, String problem) {
		givenUnits();

		assertThatThrownBy(() -> service.convert(FOOD_OID, "RAW", amount, "GRAM", toUnit))
				.isInstanceOf(InvalidValueException.class)
				.hasMessage("Invalid amount: the value is " + problem + ", it must be at least 0");
	}

	@Test
	void shouldConvertAmountZero() {
		givenUnits();

		assertThat(service.convert(FOOD_OID, "RAW", BigDecimal.ZERO, "KILOGRAM", "GRAM")).isEqualByComparingTo("0");
	}

	@Test
	void shouldConvertWithinMassByFactors() {
		givenUnits();

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("2"), "KILOGRAM", "GRAM")).isEqualByComparingTo("2000");
		verifyNoInteractions(conversionRepo);
	}

	@Test
	void shouldConvertWithinVolumeByFactors() {
		givenUnits();

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("2"), "TABLESPOON", "TEASPOON")).isEqualByComparingTo("6");
	}

	@Test
	void shouldConvertCountUnitWithFoodSpecificRow() {
		givenUnits();
		givenConversions("BOILED", row("BOILED", "PIECE", "50", "GRAM"));

		assertThat(service.convert(FOOD_OID, "BOILED", new BigDecimal("2"), "PIECE", "GRAM")).isEqualByComparingTo("100");
	}

	@Test
	void shouldConvertVolumeUnitToMassWithFoodSpecificRow() {
		givenUnits();
		givenConversions("RAW", row("RAW", "CUP", "185", "GRAM"));

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("2"), "CUP", "KILOGRAM")).isEqualByComparingTo("0.37");
	}

	@Test
	void shouldConvertMassIntoFoodSpecificTargetUnit() {
		givenUnits();
		givenConversions("RAW", row("RAW", "CUP", "185", "GRAM"));

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("370"), "GRAM", "CUP")).isEqualByComparingTo("2");
	}

	@Test
	void shouldConvertVolumeToMassWithDensityRow() {
		givenUnits();
		givenConversions("RAW", row("RAW", "MILLILITER", "1.03", "GRAM"));

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("1"), "LITER", "GRAM")).isEqualByComparingTo("1030");
	}

	@Test
	void shouldConvertMassToVolumeWithDensityRow() {
		givenUnits();
		givenConversions("RAW", row("RAW", "MILLILITER", "1.03", "GRAM"));

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("1030"), "GRAM", "LITER")).isEqualByComparingTo("1");
	}

	@Test
	void shouldConvertMassToVolumeWithReverseDensityRow() {
		givenUnits();
		givenConversions("RAW", row("RAW", "GRAM", "2", "MILLILITER"));

		assertThat(service.convert(FOOD_OID, "RAW", new BigDecimal("3"), "GRAM", "TEASPOON")).isEqualByComparingTo("1.2");
	}

	@Test
	void shouldThrowUnconvertibleUnitWhenNoFoodSpecificRowExists() {
		givenUnits();
		givenConversions("RAW");

		assertThatThrownBy(() -> service.convert(FOOD_OID, "RAW", BigDecimal.ONE, "PIECE", "GRAM"))
				.isInstanceOf(UnconvertibleUnitException.class).hasMessageContaining("PIECE").hasMessageContaining("GRAM");
	}

	@Test
	void shouldThrowUnconvertibleUnitBetweenMassAndVolumeWithoutDensity() {
		givenUnits();
		givenConversions("RAW");

		assertThatThrownBy(() -> service.convert(FOOD_OID, "RAW", BigDecimal.ONE, "CUP", "GRAM"))
				.isInstanceOf(UnconvertibleUnitException.class);
	}

	@Test
	void shouldThrowInvalidUnitForUnknownUnit() {
		givenUnits();

		assertThatThrownBy(() -> service.convert(FOOD_OID, "RAW", BigDecimal.ONE, "HANDFUL", "GRAM"))
				.isInstanceOf(InvalidUnitException.class).hasMessageContaining("HANDFUL");
	}

	@ParameterizedTest
	@CsvSource({ "2.5, PIECE, PIECE, 2.5", "1.2, KILOGRAM, GRAM, 1200", "3, TEASPOON, TABLESPOON, 1", "0, CUP, LITER, 0" })
	void shouldConvertWithoutFoodWithinUnitType(BigDecimal amount, String from, String to, BigDecimal expected) {
		givenUnits();

		assertThat(service.convert(amount, from, to)).isEqualByComparingTo(expected);
		verifyNoInteractions(conversionRepo);
	}

	@ParameterizedTest
	@CsvSource({ "CUP, GRAM", "PIECE, GRAM", "PORTION, PIECE" })
	void shouldThrowUnconvertibleUnitWithoutFood(String from, String to) {
		givenUnits();

		assertThatThrownBy(() -> service.convert(BigDecimal.ONE, from, to))
				.isInstanceOf(UnconvertibleUnitException.class).hasMessage("Cannot convert " + from + " into " + to);
		verifyNoInteractions(conversionRepo);
	}

	@ParameterizedTest
	@CsvSource({ "HANDFUL, GRAM, HANDFUL", "GRAM, HANDFUL, HANDFUL", ", GRAM, null", "GRAM, , null" })
	void shouldThrowInvalidUnitWithoutFood(String from, String to, String invalid) {
		givenUnits();

		assertThatThrownBy(() -> service.convert(BigDecimal.ONE, from, to))
				.isInstanceOf(InvalidUnitException.class).hasMessage("Invalid unit: " + invalid);
	}

	@ParameterizedTest
	@CsvSource({ ", missing", "-1, too small" })
	void shouldRejectMissingAndNegativeAmountWithoutFood(BigDecimal amount, String problem) {
		givenUnits();

		assertThatThrownBy(() -> service.convert(amount, "GRAM", "GRAM")).isInstanceOf(InvalidValueException.class)
				.hasMessage("Invalid amount: the value is " + problem + ", it must be at least 0");
	}

	@Test
	void shouldCalculateNutritionForReferenceUnitRoundedToTwoDecimals() {
		givenUnits();
		givenRice();

		NutritionValuesDTO values = service.calculateNutrition(FOOD_OID, "RAW", new BigDecimal("150"), "GRAM");

		assertThat(values.getCalories()).isEqualTo(new BigDecimal("540.00"));
		assertThat(values.getProteins()).isEqualTo(new BigDecimal("10.20"));
		assertThat(values.getCarbs()).isEqualTo(new BigDecimal("119.93"));
		assertThat(values.getFat()).isEqualTo(new BigDecimal("0.90"));
		assertThat(values.getFiber()).isNull();
	}

	@Test
	void shouldCalculateNutritionForConvertedUnit() {
		givenUnits();
		givenRice();
		givenConversions("RAW", row("RAW", "CUP", "185", "GRAM"));

		NutritionValuesDTO values = service.calculateNutrition(FOOD_OID, "RAW", BigDecimal.ONE, "CUP");

		assertThat(values.getCalories()).isEqualTo(new BigDecimal("666.00"));
	}

	@Test
	void shouldThrowUnknownFoodWhenCalculatingForMissingFood() {
		when(foodRepo.findById(FOOD_OID)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.calculateNutrition(FOOD_OID, "RAW", BigDecimal.ONE, "GRAM"))
				.isInstanceOf(UnknownFoodException.class).hasMessageContaining(FOOD_OID.toString());
	}

	@Test
	void shouldThrowMissingNutritionProfileWhenPreparationStateHasNoProfile() {
		givenRice();

		assertThatThrownBy(() -> service.calculateNutrition(FOOD_OID, "FRIED", BigDecimal.ONE, "GRAM"))
				.isInstanceOf(MissingNutritionProfileException.class).hasMessageContaining("FRIED");
	}

	private void givenUnits() {
		lenient().when(unitRepo.findById(anyString()))
				.thenAnswer(invocation -> Optional.ofNullable(UNITS.get(invocation.<String>getArgument(0))));
	}

	private void givenConversions(String prepState, FoodUnitConversion... rows) {
		when(conversionRepo.retrieveConversionsForFoodAndPreparationState(FOOD_OID, prepState)).thenReturn(List.of(rows));
	}

	private void givenRice() {
		Food rice = Food.builder().oid(FOOD_OID).foodCategory("GRAINS_CEREALS").name("Rice").enabled(true).build();
		rice.addNutritionProfile(FoodNutritionProfile.builder().id(new FoodNutritionProfileId(FOOD_OID, "RAW"))
				.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal("360.00"))
				.proteins(new BigDecimal("6.80")).carbs(new BigDecimal("79.95")).fat(new BigDecimal("0.60")).build());
		when(foodRepo.findById(FOOD_OID)).thenReturn(Optional.of(rice));
	}

	private static FoodUnitConversion row(String prepState, String unit, String amount, String baseUnit) {
		return FoodUnitConversion.builder().id(new FoodUnitConversionId(FOOD_OID, prepState, unit))
				.amount(new BigDecimal(amount)).baseUnit(baseUnit).build();
	}

	private static Unit unit(String name, String unitType, String factor) {
		return Unit.builder().name(name).unitType(unitType).toBaseFactor(factor == null ? null : new BigDecimal(factor))
				.enabled(true).build();
	}

}
