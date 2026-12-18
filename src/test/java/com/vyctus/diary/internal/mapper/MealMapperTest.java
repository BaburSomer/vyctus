/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import com.vyctus.diary.api.model.MealDTO;
import com.vyctus.diary.api.model.MealItemDTO;
import com.vyctus.diary.internal.entity.Meal;
import com.vyctus.diary.internal.entity.MealItem;

class MealMapperTest {

	private static final Date MEAL_DATE = Date.valueOf(LocalDate.of(2026, 12, 18));
	private static final Time MEAL_TIME = Time.valueOf(LocalTime.of(8, 0));

	private MealMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(MealMapper.class);
		ReflectionTestUtils.setField(this.mapper, "mealItemMapper", Mappers.getMapper(MealItemMapper.class));
	}

	@Test
	void shouldMapMealWithItemsToDto() {
		UUID userOid = UUID.randomUUID();
		Meal entity = Meal.builder().oid(UUID.randomUUID()).userOid(userOid).mealType("BREAKFAST").mealDate(MEAL_DATE)
				.mealTime(MEAL_TIME).totalCalories(new BigDecimal("230.00")).notes("with tea").version(1).createdBy("The Tester").build();
		entity.addMealItem(MealItem.builder().oid(UUID.randomUUID()).foodOid(UUID.randomUUID()).unit("g")
				.amount(new BigDecimal("50.00")).calories(new BigDecimal("80.00")).build());
		entity.addMealItem(MealItem.builder().oid(UUID.randomUUID()).foodOid(UUID.randomUUID()).unit("piece")
				.amount(new BigDecimal("2.00")).calories(new BigDecimal("150.00")).build());

		MealDTO dto = mapper.toDto(entity);

		assertThat(dto.getOid()).isEqualTo(entity.getOid());
		assertThat(dto.getUserOid()).isEqualTo(userOid);
		assertThat(dto.getMealType()).isEqualTo("BREAKFAST");
		assertThat(dto.getMealDate()).isEqualTo(MEAL_DATE);
		assertThat(dto.getMealTime()).isEqualTo(MEAL_TIME);
		assertThat(dto.getTotalCalories()).isEqualByComparingTo("230.00");
		assertThat(dto.getNotes()).isEqualTo("with tea");
		assertThat(dto.getVersion()).isEqualTo(1);
		assertThat(dto.getMealItems()).hasSize(2);
		assertThat(dto.getMealItems()).extracting(MealItemDTO::getMealOid).containsOnly(entity.getOid());
		assertThat(dto.getMealItems()).extracting(MealItemDTO::getUnit).containsExactlyInAnyOrder("g", "piece");
	}

	@Test
	void shouldMapDtoWithItemsToMealAndLinkItemsToMeal() {
		UUID userOid = UUID.randomUUID();
		MealItemDTO item1 = MealItemDTO.builder().foodOid(UUID.randomUUID()).unit("g").amount(new BigDecimal("50.00"))
				.calories(new BigDecimal("80.00")).build();
		MealItemDTO item2 = MealItemDTO.builder().recipeOid(UUID.randomUUID()).unit("portion").amount(new BigDecimal("1.00"))
				.calories(new BigDecimal("450.00")).build();
		MealDTO dto = MealDTO.builder().userOid(userOid).mealType("LUNCH").mealDate(MEAL_DATE).mealTime(MEAL_TIME)
				.mealItems(List.of(item1, item2)).build();

		Meal entity = mapper.toEntity(dto);

		assertThat(entity.getUserOid()).isEqualTo(userOid);
		assertThat(entity.getMealType()).isEqualTo("LUNCH");
		assertThat(entity.getMealDate()).isEqualTo(MEAL_DATE);
		assertThat(entity.getMealTime()).isEqualTo(MEAL_TIME);
		assertThat(entity.getCreated()).isNull();
		assertThat(entity.getCreatedBy()).isNull();
		assertThat(entity.getMealItems()).hasSize(2);
		assertThat(entity.getMealItems()).allSatisfy(item -> assertThat(item.getMeal()).isSameAs(entity));
		assertThat(entity.getMealItems()).extracting(MealItem::getUnit).containsExactlyInAnyOrder("g", "portion");
	}

	@Test
	void shouldReturnNullWhenMealIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
