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

import com.vyctus.nutrition.api.model.FoodUnitConversionDTO;
import com.vyctus.nutrition.internal.entity.FoodUnitConversion;
import com.vyctus.nutrition.internal.entity.FoodUnitConversionId;

class FoodUnitConversionMapperTest {

	private static final UUID FOOD_OID = UUID.randomUUID();

	private FoodUnitConversionMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(FoodUnitConversionMapper.class);
	}

	@Test
	void shouldMapFoodUnitConversionToDto() {
		FoodUnitConversion entity = FoodUnitConversion.builder()
				.id(new FoodUnitConversionId(FOOD_OID, "RAW", "PIECE"))
				.amount(new BigDecimal("50.000")).baseUnit("GRAM").createdBy("test").version(3).build();

		FoodUnitConversionDTO dto = mapper.toDto(entity);

		assertThat(dto.getFoodOid()).isEqualTo(FOOD_OID);
		assertThat(dto.getPrepState()).isEqualTo("RAW");
		assertThat(dto.getUnit()).isEqualTo("PIECE");
		assertThat(dto.getAmount()).isEqualByComparingTo("50");
		assertThat(dto.getBaseUnit()).isEqualTo("GRAM");
		assertThat(dto.getVersion()).isEqualTo(3);
	}

	@Test
	void shouldMapDtoToFoodUnitConversion() {
		FoodUnitConversionDTO dto = FoodUnitConversionDTO.builder().foodOid(FOOD_OID).prepState("RAW").unit("MILLILITER")
				.amount(new BigDecimal("0.910")).baseUnit("GRAM").version(1).build();

		FoodUnitConversion entity = mapper.toEntity(dto);

		assertThat(entity.getId()).isEqualTo(new FoodUnitConversionId(FOOD_OID, "RAW", "MILLILITER"));
		assertThat(entity.getAmount()).isEqualByComparingTo("0.91");
		assertThat(entity.getBaseUnit()).isEqualTo("GRAM");
		assertThat(entity.getVersion()).isEqualTo(1);
	}

	@Test
	void shouldReturnNullWhenFoodUnitConversionIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
