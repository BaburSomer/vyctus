/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

import com.vyctus.recipe.api.model.RecipeDTO;
import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.internal.entity.Recipe;
import com.vyctus.recipe.internal.entity.RecipeIngredient;

class RecipeMapperTest {

	private RecipeMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(RecipeMapper.class);
		ReflectionTestUtils.setField(this.mapper, "recipeIngredientMapper",
				Mappers.getMapper(RecipeIngredientMapper.class));
	}

	@Test
	void shouldMapRecipeWithIngredientsToDto() {
		Recipe entity = Recipe.builder().oid(UUID.randomUUID()).name("Lentil soup").description("Soup")
				.instructions("Cook it").servings(4).yieldAmount(new BigDecimal("1200.00")).yieldUnit("GRAM")
				.recipeSource("Grandmother").enabled(false).version(3).build();
		entity.addIngredient(ingredient("RAW"));
		entity.addIngredient(ingredient("BOILED"));

		RecipeDTO dto = mapper.toDto(entity);

		assertThat(dto.getOid()).isEqualTo(entity.getOid());
		assertThat(dto.getName()).isEqualTo("Lentil soup");
		assertThat(dto.getDescription()).isEqualTo("Soup");
		assertThat(dto.getInstructions()).isEqualTo("Cook it");
		assertThat(dto.getServings()).isEqualTo(4);
		assertThat(dto.getYieldAmount()).isEqualByComparingTo("1200");
		assertThat(dto.getYieldUnit()).isEqualTo("GRAM");
		assertThat(dto.getRecipeSource()).isEqualTo("Grandmother");
		assertThat(dto.getEnabled()).isFalse();
		assertThat(dto.getVersion()).isEqualTo(3);
		assertThat(dto.getIngredients()).extracting(RecipeIngredientDTO::getPreparationState)
				.containsExactly("RAW", "BOILED");
		assertThat(dto.getIngredients()).extracting(RecipeIngredientDTO::getRecipeOid).containsOnly(entity.getOid());
	}

	@Test
	void shouldMapDtoToRecipeAndLinkIngredientsInOrder() {
		RecipeDTO dto = RecipeDTO.builder().name("Lentil soup").description("Soup").instructions("Cook it").servings(4)
				.yieldAmount(new BigDecimal("1200.00")).yieldUnit("GRAM").recipeSource("Grandmother")
				.ingredients(List.of(ingredientDto("RAW"), ingredientDto("BOILED"))).build();

		Recipe entity = mapper.toEntity(dto);

		assertThat(entity.getName()).isEqualTo("Lentil soup");
		assertThat(entity.getDescription()).isEqualTo("Soup");
		assertThat(entity.getInstructions()).isEqualTo("Cook it");
		assertThat(entity.getServings()).isEqualTo(4);
		assertThat(entity.getYieldAmount()).isEqualByComparingTo("1200");
		assertThat(entity.getYieldUnit()).isEqualTo("GRAM");
		assertThat(entity.getRecipeSource()).isEqualTo("Grandmother");
		assertThat(entity.getIngredients()).extracting(RecipeIngredient::getPreparationState)
				.containsExactly("RAW", "BOILED");
		assertThat(entity.getIngredients()).extracting(RecipeIngredient::getPosition).containsExactly(0, 1);
		assertThat(entity.getIngredients()).extracting(RecipeIngredient::getRecipe).containsOnly(entity);
	}

	@Test
	void shouldMapEnabledStateOfDtoAndEnableRecipeWithoutOne() {
		assertThat(mapper.toEntity(new RecipeDTO()).isEnabled()).isTrue();
		assertThat(mapper.toEntity(RecipeDTO.builder().enabled(false).build()).isEnabled()).isFalse();
	}

	@Test
	void shouldMapRecipeWithoutIngredients() {
		assertThat(new RecipeDTO().getIngredients()).isEmpty();
		assertThat(mapper.toEntity(new RecipeDTO()).getIngredients()).isEmpty();
	}

	@Test
	void shouldReturnNullWhenRecipeIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

	private static RecipeIngredient ingredient(String preparationState) {
		return RecipeIngredient.builder().foodOid(UUID.randomUUID()).preparationState(preparationState).unit("GRAM")
				.amount(new BigDecimal("100.00")).build();
	}

	private static RecipeIngredientDTO ingredientDto(String preparationState) {
		return RecipeIngredientDTO.builder().foodOid(UUID.randomUUID()).preparationState(preparationState).unit("GRAM")
				.amount(new BigDecimal("100.00")).build();
	}
}
