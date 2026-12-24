/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.nutrition.api.model.FoodCategoryDTO;
import com.vyctus.nutrition.internal.entity.FoodCategory;

class FoodCategoryMapperTest {

	private FoodCategoryMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(FoodCategoryMapper.class);
	}

	@Test
	void shouldMapFoodCategoryToDto() {
		FoodCategory entity = FoodCategory.builder().name("FRUITS").description("DESCR_FRUITS").enabled(true).build();

		FoodCategoryDTO dto = mapper.toDto(entity);

		assertThat(dto.getName()).isEqualTo("FRUITS");
		assertThat(dto.getDescription()).isEqualTo("DESCR_FRUITS");
		assertThat(dto.isEnabled()).isTrue();
	}

	@Test
	void shouldMapDtoToFoodCategory() {
		FoodCategoryDTO dto = FoodCategoryDTO.builder().name("FRUITS").description("DESCR_FRUITS").enabled(false).build();

		FoodCategory entity = mapper.toEntity(dto);

		assertThat(entity.getName()).isEqualTo("FRUITS");
		assertThat(entity.getDescription()).isEqualTo("DESCR_FRUITS");
		assertThat(entity.isEnabled()).isFalse();
	}

	@Test
	void shouldReturnNullWhenFoodCategoryIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
