/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import com.vyctus.nutrition.api.model.FoodDTO;
import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.internal.entity.Food;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfileId;

class FoodMapperTest {

	private FoodMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(FoodMapper.class);
		ReflectionTestUtils.setField(this.mapper, "foodNutritionProfileMapper",
				Mappers.getMapper(FoodNutritionProfileMapper.class));
	}

	@Test
	void shouldMapFoodWithNutritionProfilesToDto() {
		UUID oid = UUID.randomUUID();
		Food entity = Food.builder().oid(oid).foodCategory("GRAINS_CEREALS").name("Rice").alternateName("Pirinç")
				.description("White rice").enabled(true).version(4).build();
		entity.addNutritionProfile(FoodNutritionProfile.builder().id(new FoodNutritionProfileId(oid, "RAW"))
				.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal("360.00")).build());

		FoodDTO dto = mapper.toDto(entity);

		assertThat(dto.getOid()).isEqualTo(oid);
		assertThat(dto.getFoodCategory()).isEqualTo("GRAINS_CEREALS");
		assertThat(dto.getName()).isEqualTo("Rice");
		assertThat(dto.getAlternateName()).isEqualTo("Pirinç");
		assertThat(dto.getDescription()).isEqualTo("White rice");
		assertThat(dto.getEnabled()).isTrue();
		assertThat(dto.getVersion()).isEqualTo(4);
		assertThat(dto.getNutritionProfiles()).extracting(FoodNutritionProfileDTO::getPrepState).containsExactly("RAW");
		assertThat(dto.getNutritionProfiles()).extracting(FoodNutritionProfileDTO::getFoodOid).containsExactly(oid);
	}

	@Test
	void shouldMapDtoToFoodAndLinkNutritionProfiles() {
		FoodDTO dto = FoodDTO.builder().foodCategory("GRAINS_CEREALS").name("Rice").enabled(true)
				.nutritionProfiles(List.of(
						FoodNutritionProfileDTO.builder().prepState("RAW").refAmount(new BigDecimal("100.00"))
								.refUnit("GRAM").calories(new BigDecimal("360.00")).build(),
						FoodNutritionProfileDTO.builder().prepState("BOILED").refAmount(new BigDecimal("100.00"))
								.refUnit("GRAM").calories(new BigDecimal("130.00")).build()))
				.build();

		Food entity = mapper.toEntity(dto);

		assertThat(entity.getName()).isEqualTo("Rice");
		assertThat(entity.getFoodCategory()).isEqualTo("GRAINS_CEREALS");
		assertThat(entity.getNutritionProfiles()).hasSize(2);
		assertThat(entity.getNutritionProfiles()).extracting(FoodNutritionProfile::getFood).containsOnly(entity);
		assertThat(entity.getNutritionProfiles()).extracting(p -> p.getId().getPrepState())
				.containsExactly("RAW", "BOILED");
	}

	@Test
	void shouldMapFoodWithoutNutritionProfiles() {
		FoodDTO dto = FoodDTO.builder().foodCategory("FRUITS").name("Apple").enabled(true).build();

		assertThat(mapper.toEntity(dto).getNutritionProfiles()).isEmpty();
		assertThat(dto.getNutritionProfiles()).isEmpty();
	}

	@Test
	void shouldMapEnabledStateOfDtoAndEnableFoodWithoutOne() {
		assertThat(mapper.toEntity(FoodDTO.builder().name("Apple").build()).isEnabled()).isTrue();
		assertThat(mapper.toEntity(FoodDTO.builder().name("Apple").enabled(false).build()).isEnabled()).isFalse();
	}

	@Test
	void shouldReturnNullWhenFoodIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
