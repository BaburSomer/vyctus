/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.diary.internal.entity.Meal;
import com.vyctus.diary.internal.entity.MealItem;

class MealItemMapperTest {

	private MealItemMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(MealItemMapper.class);
	}

	@Test
	void shouldMapMealItemToDtoWithMealOid() {
		Meal meal = Meal.builder().oid(UUID.randomUUID()).build();
		UUID foodOid = UUID.randomUUID();
		MealItem entity = MealItem.builder().oid(UUID.randomUUID()).foodOid(foodOid).preparationState("BOILED").unit("g").amount(new BigDecimal("150.00"))
				.amountSource("scale").calories(new BigDecimal("78.00")).version(1).createdBy("The Tester").build();
		meal.addMealItem(entity);

		MealItemDTO dto = mapper.toDto(entity);

		assertThat(dto.getOid()).isEqualTo(entity.getOid());
		assertThat(dto.getMealOid()).isEqualTo(meal.getOid());
		assertThat(dto.getFoodOid()).isEqualTo(foodOid);
		assertThat(dto.getRecipeOid()).isNull();
		assertThat(dto.getPreparationState()).isEqualTo("BOILED");
		assertThat(dto.getUnit()).isEqualTo("g");
		assertThat(dto.getAmount()).isEqualByComparingTo("150.00");
		assertThat(dto.getAmountSource()).isEqualTo("scale");
		assertThat(dto.getCalories()).isEqualByComparingTo("78.00");
		assertThat(dto.getVersion()).isEqualTo(1);
	}

	@Test
	void shouldMapDtoToMealItemWithoutMeal() {
		UUID recipeOid = UUID.randomUUID();
		MealItemDTO dto = MealItemDTO.builder().mealOid(UUID.randomUUID()).recipeOid(recipeOid).unit("portion")
				.amount(new BigDecimal("1.00")).calories(new BigDecimal("450.00")).build();

		MealItem entity = mapper.toEntity(dto);

		assertThat(entity.getMeal()).isNull();
		assertThat(entity.getRecipeOid()).isEqualTo(recipeOid);
		assertThat(entity.getFoodOid()).isNull();
		assertThat(entity.getUnit()).isEqualTo("portion");
		assertThat(entity.getAmount()).isEqualByComparingTo("1.00");
		assertThat(entity.getCalories()).isEqualByComparingTo("450.00");
		assertThat(entity.getCreated()).isNull();
		assertThat(entity.getCreatedBy()).isNull();
	}

	@Test
	void shouldMapPreparationStateOfDto() {
		MealItemDTO dto = MealItemDTO.builder().foodOid(UUID.randomUUID()).preparationState("RAW").build();

		assertThat(mapper.toEntity(dto).getPreparationState()).isEqualTo("RAW");
	}

	@Test
	void shouldReturnNullWhenMealItemIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
