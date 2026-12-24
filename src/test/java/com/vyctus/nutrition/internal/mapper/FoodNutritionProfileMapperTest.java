/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.nutrition.api.model.FoodNutritionProfileDTO;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfile;
import com.vyctus.nutrition.internal.entity.FoodNutritionProfileId;

class FoodNutritionProfileMapperTest {

	private static final UUID FOOD_OID = UUID.randomUUID();

	private FoodNutritionProfileMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(FoodNutritionProfileMapper.class);
	}

	@Test
	void shouldMapNutritionProfileToDto() {
		FoodNutritionProfile entity = FoodNutritionProfile.builder().id(new FoodNutritionProfileId(FOOD_OID, "BOILED"))
				.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal("130.00"))
				.proteins(new BigDecimal("2.70")).carbs(new BigDecimal("28.20")).fat(new BigDecimal("0.30"))
				.fiber(new BigDecimal("0.40")).dataSource("USDA").version(2).build();

		FoodNutritionProfileDTO dto = mapper.toDto(entity);

		assertThat(dto.getFoodOid()).isEqualTo(FOOD_OID);
		assertThat(dto.getPrepState()).isEqualTo("BOILED");
		assertThat(dto.getRefAmount()).isEqualByComparingTo("100");
		assertThat(dto.getRefUnit()).isEqualTo("GRAM");
		assertThat(dto.getCalories()).isEqualByComparingTo("130");
		assertThat(dto.getProteins()).isEqualByComparingTo("2.7");
		assertThat(dto.getCarbs()).isEqualByComparingTo("28.2");
		assertThat(dto.getFat()).isEqualByComparingTo("0.3");
		assertThat(dto.getFiber()).isEqualByComparingTo("0.4");
		assertThat(dto.getDataSource()).isEqualTo("USDA");
		assertThat(dto.getVersion()).isEqualTo(2);
		assertThat(dto.getUnitConversions()).isEmpty();
	}

	@Test
	void shouldMapDtoToNutritionProfile() {
		FoodNutritionProfileDTO dto = FoodNutritionProfileDTO.builder().foodOid(FOOD_OID).prepState("RAW")
				.refAmount(new BigDecimal("100.00")).refUnit("GRAM").calories(new BigDecimal("360.00")).build();

		FoodNutritionProfile entity = mapper.toEntity(dto);

		assertThat(entity.getId()).isEqualTo(new FoodNutritionProfileId(FOOD_OID, "RAW"));
		assertThat(entity.getRefUnit()).isEqualTo("GRAM");
		assertThat(entity.getCalories()).isEqualByComparingTo("360");
		assertThat(entity.getProteins()).isNull();
		assertThat(entity.getFood()).isNull();
	}

	@Test
	void shouldReturnNullWhenNutritionProfileIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
