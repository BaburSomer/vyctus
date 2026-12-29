/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.service.impl;

import static org.mockito.Mockito.doThrow;
import static com.vyctus.common.logging.LogAssertions.assertOnlyLogged;
import static com.vyctus.common.logging.LogAssertions.assertNothingLogged;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.nutrition.api.exception.DuplicateNutritionProfileException;
import com.vyctus.nutrition.api.exception.DuplicateUnitConversionException;
import com.vyctus.nutrition.api.exception.InvalidFoodCategoryException;
import com.vyctus.nutrition.api.exception.InvalidPreparationStateException;
import com.vyctus.nutrition.api.exception.InvalidUnitException;
import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.api.model.FoodUnitConversionDTO;
import com.vyctus.nutrition.api.service.FoodCategoryService;
import com.vyctus.nutrition.api.service.PreparationStateService;
import com.vyctus.nutrition.api.service.UnitService;
import com.vyctus.nutrition.internal.entity.Food;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfileId;
import com.vyctus.nutrition.internal.entity.FoodUnitConversion;
import com.vyctus.nutrition.internal.entity.FoodUnitConversionId;
import com.vyctus.nutrition.internal.mapper.FoodMapper;
import com.vyctus.nutrition.internal.mapper.FoodNutritionProfileMapper;
import com.vyctus.nutrition.internal.mapper.FoodUnitConversionMapper;
import com.vyctus.nutrition.internal.repository.FoodRepository;
import com.vyctus.nutrition.internal.repository.FoodUnitConversionRepository;

/**
 * The mappers are the real MapStruct implementations; repositories and the other services are mocks.
 */
@ExtendWith(MockitoExtension.class)
class FoodServiceImplTest {

	private static final Integer VERSION = 3;
	private static final UUID FOOD_OID = UUID.randomUUID();

	@Mock
	private FoodRepository repo;

	@Mock
	private FoodUnitConversionRepository conversionRepo;

	@Mock
	private FoodCategoryService foodCategoryService;

	@Mock
	private PreparationStateService preparationStateService;

	@Mock
	private UnitService unitService;

	private FoodServiceImpl service;

	@BeforeEach
	void setUp() {
		FoodNutritionProfileMapper profileMapper = Mappers.getMapper(FoodNutritionProfileMapper.class);
		FoodMapper foodMapper = Mappers.getMapper(FoodMapper.class);
		ReflectionTestUtils.setField(foodMapper, "foodNutritionProfileMapper", profileMapper);

		this.service = new FoodServiceImpl(repo, conversionRepo, foodMapper, Mappers.getMapper(FoodUnitConversionMapper.class),
				foodCategoryService, preparationStateService, unitService);
	}

	@Test
	void shouldFindFoodByOidWithProfilesAndConversions() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(storedRice()));
		when(conversionRepo.retrieveConversionsForFood(FOOD_OID)).thenReturn(List.of(
				conversion("BOILED", "WATER_GLASS", "160.000"), conversion("RAW", "WATER_GLASS", "185.000")));

		FoodDTO found = service.findFoodByOid(FOOD_OID).orElseThrow();

		assertThat(found.getName()).isEqualTo("Rice");
		assertThat(found.getNutritionProfiles()).extracting(FoodNutritionProfileDTO::getPrepState)
				.containsExactlyInAnyOrder("RAW", "BOILED");
		assertThat(profile(found, "RAW").getUnitConversions()).extracting(FoodUnitConversionDTO::getAmount)
				.usingComparatorForType(BigDecimal::compareTo, BigDecimal.class).containsExactly(new BigDecimal("185"));
		assertThat(profile(found, "BOILED").getUnitConversions()).extracting(FoodUnitConversionDTO::getUnit)
				.containsExactly("WATER_GLASS");
	}

	@Test
	void shouldReturnEmptyWhenFoodDoesNotExist() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.empty());

		assertThat(service.findFoodByOid(FOOD_OID)).isEmpty();
	}

	@Test
	void shouldRetrieveFoodsForCategory() {
		when(repo.retrieveFoodsForCategory("GRAINS_CEREALS")).thenReturn(List.of(storedRice()));
		when(conversionRepo.retrieveConversionsForFood(FOOD_OID)).thenReturn(List.of());

		assertThat(service.retrieveFoodsForCategory("GRAINS_CEREALS")).extracting(FoodDTO::getName).containsExactly("Rice");
	}

	@Test
	void shouldAcceptEnabledFoodAsValid() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(storedRice()));

		assertThat(service.isValidFood(FOOD_OID)).isTrue();
	}

	@Test
	void shouldRejectDisabledFood() {
		Food rice = storedRice();
		rice.setEnabled(false);
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(rice));

		assertThat(service.isValidFood(FOOD_OID)).isFalse();
	}

	@Test
	void shouldRejectUnknownFood() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.empty());

		assertThat(service.isValidFood(FOOD_OID)).isFalse();
	}

	@Test
	void shouldRejectNullFoodWithoutRepositoryCall() {
		assertThat(service.isValidFood(null)).isFalse();
		verifyNoInteractions(repo);
	}

	@Test
	void shouldInsertFoodWithProfilesAndConversions() {
		givenValidReferenceData();
		when(repo.saveAndFlush(any(Food.class))).thenAnswer(invocation -> {
			Food food = invocation.getArgument(0);
			food.setOid(FOOD_OID);
			food.getNutritionProfiles().forEach(p -> p.getId().setFoodOid(FOOD_OID));
			return food;
		});
		when(conversionRepo.retrieveConversionsForFood(FOOD_OID)).thenReturn(List.of(conversion("RAW", "WATER_GLASS", "185.000")));

		FoodDTO inserted = service.insert(riceDto("RAW", "BOILED"));

		assertThat(inserted.getOid()).isEqualTo(FOOD_OID);
		assertThat(inserted.getNutritionProfiles()).hasSize(2);
		ArgumentCaptor<List<FoodUnitConversion>> saved = conversionCaptor();
		verify(conversionRepo).saveAll(saved.capture());
		assertThat(saved.getValue()).extracting(FoodUnitConversion::getId)
				.containsExactly(new FoodUnitConversionId(FOOD_OID, "RAW", "WATER_GLASS"));
	}

	@Test
	void shouldRejectInsertWithInvalidFoodCategory() {
		when(foodCategoryService.isValidFoodCategory("SWEETS")).thenReturn(false);
		FoodDTO dto = riceDto("RAW");
		dto.setFoodCategory("SWEETS");

		assertThatThrownBy(() -> service.insert(dto)).isInstanceOf(InvalidFoodCategoryException.class)
				.hasMessageContaining("SWEETS");
		verify(repo, never()).saveAndFlush(any());
	}

	@Test
	void shouldRejectInsertWithInvalidPreparationState() {
		when(foodCategoryService.isValidFoodCategory("GRAINS_CEREALS")).thenReturn(true);
		when(preparationStateService.isValidPreparationState("STEAMED")).thenReturn(false);

		assertThatThrownBy(() -> service.insert(riceDto("STEAMED"))).isInstanceOf(InvalidPreparationStateException.class)
				.hasMessageContaining("STEAMED");
		verify(repo, never()).saveAndFlush(any());
	}

	@Test
	void shouldRejectInsertWithInvalidReferenceUnit() {
		when(foodCategoryService.isValidFoodCategory("GRAINS_CEREALS")).thenReturn(true);
		when(preparationStateService.isValidPreparationState("RAW")).thenReturn(true);
		when(unitService.isValidUnit("HANDFUL")).thenReturn(false);
		FoodDTO dto = riceDto("RAW");
		dto.getNutritionProfiles().get(0).setRefUnit("HANDFUL");

		assertThatThrownBy(() -> service.insert(dto)).isInstanceOf(InvalidUnitException.class).hasMessageContaining("HANDFUL");
		verify(repo, never()).saveAndFlush(any());
	}

	@Test
	void shouldRejectInsertWithInvalidConversionUnit() {
		when(foodCategoryService.isValidFoodCategory("GRAINS_CEREALS")).thenReturn(true);
		when(preparationStateService.isValidPreparationState("RAW")).thenReturn(true);
		when(unitService.isValidUnit("GRAM")).thenReturn(true);
		when(unitService.isValidUnit("HANDFUL")).thenReturn(false);
		FoodDTO dto = riceDto("RAW");
		dto.getNutritionProfiles().get(0).getUnitConversions().get(0).setUnit("HANDFUL");

		assertThatThrownBy(() -> service.insert(dto)).isInstanceOf(InvalidUnitException.class).hasMessageContaining("HANDFUL");
		verify(repo, never()).saveAndFlush(any());
	}

	@Test
	void shouldUpdateFoodAndMergeProfilesAndReplaceConversions() {
		givenValidReferenceData();
		Food stored = storedRice();
		FoodNutritionProfile storedRaw = stored.getNutritionProfiles().stream()
				.filter(p -> p.getId().getPrepState().equals("RAW")).findFirst().orElseThrow();
		List<FoodUnitConversion> oldConversions = List.of(conversion("RAW", "WATER_GLASS", "185.000"));
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));
		when(conversionRepo.retrieveConversionsForFood(FOOD_OID)).thenReturn(oldConversions, List.of());
		when(repo.saveAndFlush(stored)).thenReturn(stored);
		FoodDTO dto = riceDto("RAW", "FRIED");
		dto.setName("White rice");
		dto.setAlternateName("Pirinç");
		dto.getNutritionProfiles().get(0).setCalories(new BigDecimal("365.00"));

		FoodDTO updated = service.update(FOOD_OID, dto).orElseThrow();

		assertThat(updated.getName()).isEqualTo("White rice");
		assertThat(updated.getAlternateName()).isEqualTo("Pirinç");
		assertThat(updated.getNutritionProfiles()).extracting(FoodNutritionProfileDTO::getPrepState)
				.containsExactlyInAnyOrder("RAW", "FRIED");
		assertThat(stored.getNutritionProfiles()).contains(storedRaw);
		assertThat(storedRaw.getCalories()).isEqualByComparingTo("365");
		verify(conversionRepo).deleteAll(oldConversions);
		ArgumentCaptor<List<FoodUnitConversion>> saved = conversionCaptor();
		verify(conversionRepo).saveAll(saved.capture());
		assertThat(saved.getValue()).extracting(FoodUnitConversion::getId)
				.containsExactly(new FoodUnitConversionId(FOOD_OID, "RAW", "WATER_GLASS"));
	}

	@Test
	void shouldReturnEmptyWhenUpdatingUnknownFood() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.empty());

		assertThat(service.update(FOOD_OID, riceDto("RAW"))).isEmpty();
	}

	@Test
	void shouldRejectUpdateWithInvalidFoodCategory() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(storedRice()));
		when(foodCategoryService.isValidFoodCategory("SWEETS")).thenReturn(false);
		FoodDTO dto = riceDto("RAW");
		dto.setFoodCategory("SWEETS");

		assertThatThrownBy(() -> service.update(FOOD_OID, dto)).isInstanceOf(InvalidFoodCategoryException.class);
		verify(repo, never()).saveAndFlush(any());
	}

	@Test
	void shouldPatchOnlyGivenFields() {
		Food stored = storedRice();
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));
		when(repo.saveAndFlush(stored)).thenReturn(stored);
		when(conversionRepo.retrieveConversionsForFood(FOOD_OID)).thenReturn(List.of());
		FoodDTO patch = FoodDTO.builder().alternateName("Pirinç").nutritionProfiles(null).version(VERSION).build();

		FoodDTO patched = service.patchByOid(FOOD_OID, patch).orElseThrow();

		assertThat(patched.getAlternateName()).isEqualTo("Pirinç");
		assertThat(patched.getName()).isEqualTo("Rice");
		assertThat(patched.getFoodCategory()).isEqualTo("GRAINS_CEREALS");
		assertThat(patched.getNutritionProfiles()).hasSize(2);
		verifyNoInteractions(foodCategoryService);
	}

	@Test
	void shouldRejectPatchWithInvalidFoodCategory() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(storedRice()));
		when(foodCategoryService.isValidFoodCategory("SWEETS")).thenReturn(false);
		FoodDTO patch = FoodDTO.builder().foodCategory("SWEETS").version(VERSION).build();

		assertThatThrownBy(() -> service.patchByOid(FOOD_OID, patch)).isInstanceOf(InvalidFoodCategoryException.class);
		verify(repo, never()).saveAndFlush(any());
	}

	@Test
	void shouldDisableFood() {
		Food stored = storedRice();
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));

		assertThat(service.disableByOid(FOOD_OID)).isTrue();
		assertThat(stored.isEnabled()).isFalse();
		verify(repo).saveAndFlush(stored);
	}

	@Test
	void shouldReturnFalseWhenDisablingUnknownFood() {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.empty());

		assertThat(service.disableByOid(FOOD_OID)).isFalse();
		verify(repo, never()).saveAndFlush(any());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectUpdateWhenVersionIsMissingOrNotCurrent(Integer version) {
		Food stored = storedRice();
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));
		FoodDTO dto = riceDto("RAW");
		dto.setName("White rice");
		dto.setVersion(version);

		assertThatThrownBy(() -> service.update(FOOD_OID, dto)).isInstanceOf(StaleVersionException.class);

		assertThat(stored.getName()).isEqualTo("Rice");
		verify(repo, never()).saveAndFlush(any());
		verifyNoInteractions(conversionRepo, foodCategoryService);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectPatchWhenVersionIsMissingOrNotCurrent(Integer version) {
		Food stored = storedRice();
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));
		FoodDTO dto = riceDto("RAW");
		dto.setName("White rice");
		dto.setVersion(version);

		assertThatThrownBy(() -> service.patchByOid(FOOD_OID, dto)).isInstanceOf(StaleVersionException.class);

		assertThat(stored.getName()).isEqualTo("Rice");
		verify(repo, never()).saveAndFlush(any());
		verifyNoInteractions(conversionRepo, foodCategoryService);
	}

	@ParameterizedTest
	@CsvSource({ ", missing", "0.004, too small", "-1, too small", "10000, too large" })
	void shouldRejectInsertAndUpdateWithInvalidReferenceAmount(BigDecimal amount, String problem) {
		FoodDTO dto = riceDto("RAW", "BOILED");
		dto.getNutritionProfiles().get(1).setRefAmount(amount);

		assertInsertAndUpdateAreRejected(dto, InvalidValueException.class, "Invalid nutritionProfiles[1].refAmount: the value is "
				+ problem + ", it must be between 0.01 and 9999.99");
	}

	@Test
	void shouldRejectInsertAndUpdateWithoutCalories() {
		FoodDTO dto = riceDto("RAW");
		dto.getNutritionProfiles().get(0).setCalories(null);

		assertInsertAndUpdateAreRejected(dto, InvalidValueException.class,
				"Invalid nutritionProfiles[0].calories: the value is missing, it must be between 0 and 9999.99");
	}

	static Stream<Arguments> nutrients() {
		return Stream.of(
				nutrient("calories", FoodNutritionProfileDTO::setCalories),
				nutrient("proteins", FoodNutritionProfileDTO::setProteins),
				nutrient("carbs", FoodNutritionProfileDTO::setCarbs),
				nutrient("fat", FoodNutritionProfileDTO::setFat),
				nutrient("fiber", FoodNutritionProfileDTO::setFiber));
	}

	private static Arguments nutrient(String field, BiConsumer<FoodNutritionProfileDTO, BigDecimal> setter) {
		return Arguments.of(field, setter);
	}

	@ParameterizedTest
	@MethodSource("nutrients")
	void shouldRejectInsertAndUpdateWithNegativeNutrient(String field,
			BiConsumer<FoodNutritionProfileDTO, BigDecimal> setter) {
		FoodDTO dto = riceDto("RAW");
		setter.accept(dto.getNutritionProfiles().get(0), new BigDecimal("-0.01"));

		assertInsertAndUpdateAreRejected(dto, InvalidValueException.class, "Invalid nutritionProfiles[0]." + field
				+ ": the value is too small, it must be between 0 and 9999.99");
	}

	@ParameterizedTest
	@CsvSource({ ", missing", "0.0004, too small", "10000000, too large" })
	void shouldRejectInsertAndUpdateWithInvalidConversionAmount(BigDecimal amount, String problem) {
		FoodDTO dto = riceDto("RAW");
		dto.getNutritionProfiles().get(0).getUnitConversions().get(0).setAmount(amount);

		assertInsertAndUpdateAreRejected(dto, InvalidValueException.class,
				"Invalid nutritionProfiles[0].unitConversions[0].amount: the value is " + problem
						+ ", it must be between 0.001 and 9999999.999");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "KILOGRAM", "gram" })
	void shouldRejectInsertAndUpdateWithInvalidBaseUnit(String baseUnit) {
		FoodDTO dto = riceDto("RAW");
		dto.getNutritionProfiles().get(0).getUnitConversions().get(0).setBaseUnit(baseUnit);

		assertInsertAndUpdateAreRejected(dto, InvalidUnitException.class,
				"Invalid unit: " + baseUnit + ", nutritionProfiles[0].unitConversions[0].baseUnit must be GRAM or MILLILITER");
	}

	@Test
	void shouldRejectInsertAndUpdateWithConversionIntoSameUnit() {
		FoodDTO dto = riceDto("RAW");
		dto.getNutritionProfiles().get(0).getUnitConversions().get(0).setUnit("GRAM");

		assertInsertAndUpdateAreRejected(dto, InvalidUnitException.class,
				"Invalid unit: GRAM, nutritionProfiles[0].unitConversions[0].baseUnit must differ from the unit of the conversion");
	}

	@Test
	void shouldRejectInsertAndUpdateWithRepeatedPreparationState() {
		assertInsertAndUpdateAreRejected(riceDto("RAW", "BOILED", "RAW"), DuplicateNutritionProfileException.class,
				"Duplicate nutrition profile: the preparation state RAW is used more than once, "
						+ "a food has at most one profile per preparation state");
	}

	@Test
	void shouldRejectInsertAndUpdateWithRepeatedConversionUnit() {
		FoodDTO dto = riceDto("RAW");
		List<FoodUnitConversionDTO> conversions = dto.getNutritionProfiles().get(0).getUnitConversions();
		conversions.add(FoodUnitConversionDTO.builder().unit("WATER_GLASS").amount(new BigDecimal("190.000"))
				.baseUnit("GRAM").build());

		assertInsertAndUpdateAreRejected(dto, DuplicateUnitConversionException.class,
				"Duplicate unit conversion: the unit WATER_GLASS is used more than once in the profile RAW, "
						+ "a profile has at most one conversion per unit");
	}

	@Test
	void shouldRejectInsertAndUpdateWithoutProfileList() {
		FoodDTO dto = riceDto("RAW");
		dto.setNutritionProfiles(null);

		assertInsertAndUpdateAreRejected(dto, InvalidValueException.class,
				"Invalid nutritionProfiles: the list is missing, use an empty list for none");
	}

	@Test
	void shouldRejectInsertAndUpdateWithoutConversionList() {
		FoodDTO dto = riceDto("RAW");
		dto.getNutritionProfiles().get(0).setUnitConversions(null);

		assertInsertAndUpdateAreRejected(dto, InvalidValueException.class,
				"Invalid nutritionProfiles[0].unitConversions: the list is missing, use an empty list for none");
	}

	@Test
	void shouldRejectInsertAndUpdateWithMissingListEntry() {
		FoodDTO withoutProfile = riceDto("RAW");
		withoutProfile.getNutritionProfiles().add(null);
		FoodDTO withoutConversion = riceDto("RAW");
		withoutConversion.getNutritionProfiles().get(0).getUnitConversions().add(null);

		assertInsertAndUpdateAreRejected(withoutProfile, InvalidValueException.class,
				"Invalid nutritionProfiles[1]: the entry is missing, every entry of the list must be a nutrition profile");
		assertInsertAndUpdateAreRejected(withoutConversion, InvalidValueException.class,
				"Invalid nutritionProfiles[0].unitConversions[1]: the entry is missing, "
						+ "every entry of the list must be a unit conversion");
	}

	@ParameterizedTest
	@CsvSource({ ", false", "false, false", "true, true" })
	void shouldChangeEnabledStateOnUpdateAndPatchOnlyWhenGiven(Boolean given, boolean expected) {
		givenValidReferenceData();
		Food updated = storedRice();
		updated.setEnabled(false);
		Food patched = storedRice();
		patched.setEnabled(false);
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(updated), Optional.of(patched));
		when(repo.saveAndFlush(any(Food.class))).thenAnswer(invocation -> invocation.getArgument(0));
		when(conversionRepo.retrieveConversionsForFood(FOOD_OID)).thenReturn(List.of());
		FoodDTO dto = riceDto("RAW", "BOILED");
		dto.setEnabled(given);

		assertThat(service.update(FOOD_OID, dto).orElseThrow().getEnabled()).isEqualTo(expected);
		assertThat(service.patchByOid(FOOD_OID, dto).orElseThrow().getEnabled()).isEqualTo(expected);

		assertThat(updated.isEnabled()).isEqualTo(expected);
		assertThat(patched.isEnabled()).isEqualTo(expected);
	}

	private void assertInsertAndUpdateAreRejected(FoodDTO dto, Class<? extends Exception> type, String message) {
		givenValidReferenceData();
		Food stored = storedRice();
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));
		dto.setName("White rice");

		assertThatThrownBy(() -> service.insert(dto)).isInstanceOf(type).hasMessage(message);
		assertThatThrownBy(() -> service.update(FOOD_OID, dto)).isInstanceOf(type).hasMessage(message);

		assertThat(stored.getName()).isEqualTo("Rice");
		verify(repo, never()).saveAndFlush(any());
		verify(repo, never()).flush();
		verifyNoInteractions(conversionRepo);
	}

	private void givenValidReferenceData() {
		lenient().when(foodCategoryService.isValidFoodCategory(anyString())).thenReturn(true);
		lenient().when(preparationStateService.isValidPreparationState(anyString())).thenReturn(true);
		lenient().when(unitService.isValidUnit(anyString())).thenReturn(true);
	}

	private Food storedRice() {
		Food rice = Food.builder().oid(FOOD_OID).foodCategory("GRAINS_CEREALS").name("Rice").description("Rice")
				.enabled(true).version(VERSION).build();
		rice.addNutritionProfile(storedProfile("RAW", "360.00"));
		rice.addNutritionProfile(storedProfile("BOILED", "130.00"));
		return rice;
	}

	private FoodNutritionProfile storedProfile(String prepState, String calories) {
		return FoodNutritionProfile.builder().id(new FoodNutritionProfileId(FOOD_OID, prepState))
				.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal(calories)).build();
	}

	private FoodUnitConversion conversion(String prepState, String unit, String amount) {
		return FoodUnitConversion.builder().id(new FoodUnitConversionId(FOOD_OID, prepState, unit))
				.amount(new BigDecimal(amount)).baseUnit("GRAM").build();
	}

	private FoodDTO riceDto(String... prepStates) {
		List<FoodNutritionProfileDTO> profiles = new ArrayList<>();
		for (int i = 0; i < prepStates.length; i++) {
			List<FoodUnitConversionDTO> conversions = new ArrayList<>();
			if (i == 0) {
				conversions.add(FoodUnitConversionDTO.builder().unit("WATER_GLASS").amount(new BigDecimal("185.000"))
						.baseUnit("GRAM").build());
			}
			profiles.add(FoodNutritionProfileDTO.builder().prepState(prepStates[i]).refAmount(new BigDecimal("100.00"))
					.refUnit("GRAM").calories(new BigDecimal("360.00")).unitConversions(conversions).build());
		}
		return FoodDTO.builder().foodCategory("GRAINS_CEREALS").name("Rice").enabled(true)
				.nutritionProfiles(profiles).version(VERSION).build();
	}

	private FoodNutritionProfileDTO profile(FoodDTO food, String prepState) {
		return food.getNutritionProfiles().stream().filter(p -> p.getPrepState().equals(prepState)).findFirst().orElseThrow();
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private ArgumentCaptor<List<FoodUnitConversion>> conversionCaptor() {
		return (ArgumentCaptor) ArgumentCaptor.forClass(List.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogInsertedFood(CapturedOutput output) {
		givenValidReferenceData();
		when(repo.saveAndFlush(any(Food.class))).thenAnswer(invocation -> {
			Food food = invocation.getArgument(0);
			food.setOid(FOOD_OID);
			return food;
		});

		service.insert(riceDto("RAW"));

		assertOnlyLogged(output, FoodServiceImpl.class, LogLevel.INFO, "Food " + FOOD_OID + " inserted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogUpdatedFood(CapturedOutput output) {
		givenValidReferenceData();
		Food stored = storedRice();
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));
		when(repo.saveAndFlush(stored)).thenReturn(stored);

		service.update(FOOD_OID, riceDto("RAW"));

		assertOnlyLogged(output, FoodServiceImpl.class, LogLevel.INFO, "Food " + FOOD_OID + " updated");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogPatchedFood(CapturedOutput output) {
		Food stored = storedRice();
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));
		when(repo.saveAndFlush(stored)).thenReturn(stored);

		service.patchByOid(FOOD_OID, FoodDTO.builder().name("White rice").version(VERSION).build());

		assertOnlyLogged(output, FoodServiceImpl.class, LogLevel.INFO, "Food " + FOOD_OID + " patched");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogDisabledFood(CapturedOutput output) {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(storedRice()));

		service.disableByOid(FOOD_OID);

		assertOnlyLogged(output, FoodServiceImpl.class, LogLevel.INFO, "Food " + FOOD_OID + " disabled");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogWhenNoFoodIsChanged(CapturedOutput output) {
		when(repo.findById(FOOD_OID)).thenReturn(Optional.empty());
		when(foodCategoryService.isValidFoodCategory("GRAINS_CEREALS")).thenReturn(false);

		service.update(FOOD_OID, riceDto("RAW"));
		service.patchByOid(FOOD_OID, riceDto("RAW"));
		service.disableByOid(FOOD_OID);
		assertThatThrownBy(() -> service.insert(riceDto("RAW"))).isInstanceOf(InvalidFoodCategoryException.class);

		assertNothingLogged(output, FoodServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNeitherSaveNorLogWhenFoodIsAlreadyDisabled(CapturedOutput output) {
		Food stored = storedRice();
		stored.setEnabled(false);
		when(repo.findById(FOOD_OID)).thenReturn(Optional.of(stored));

		assertThat(service.disableByOid(FOOD_OID)).isTrue();
		verify(repo, never()).saveAndFlush(any());

		assertNothingLogged(output, FoodServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogInsertedFoodWhenFlushOfConversionsFails(CapturedOutput output) {
		givenValidReferenceData();
		when(repo.saveAndFlush(any(Food.class))).thenAnswer(invocation -> invocation.getArgument(0));
		doThrow(new DataIntegrityViolationException("Test")).when(conversionRepo).flush();

		assertThatThrownBy(() -> service.insert(riceDto("RAW"))).isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, FoodServiceImpl.class);
	}
}
