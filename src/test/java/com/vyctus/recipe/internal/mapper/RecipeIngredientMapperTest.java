/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.recipe.api.model.RecipeIngredientDTO;
import com.vyctus.recipe.internal.entity.Recipe;
import com.vyctus.recipe.internal.entity.RecipeIngredient;

class RecipeIngredientMapperTest {

	private final RecipeIngredientMapper mapper = Mappers.getMapper(RecipeIngredientMapper.class);

	@Test
	void shouldMapIngredientToDto() {
		UUID recipeOid = UUID.randomUUID();
		RecipeIngredient entity = RecipeIngredient.builder().oid(UUID.randomUUID())
				.recipe(Recipe.builder().oid(recipeOid).build()).position(1).foodOid(UUID.randomUUID())
				.preparationState("RAW").unit("GRAM").amount(new BigDecimal("250.00")).version(2).build();

		assertThat(mapper.toDto(entity)).isEqualTo(RecipeIngredientDTO.builder().oid(entity.getOid())
				.recipeOid(recipeOid).foodOid(entity.getFoodOid()).preparationState("RAW").unit("GRAM")
				.amount(new BigDecimal("250.00")).version(2).build());
	}

	@Test
	void shouldMapDtoToIngredientWithoutRecipeAndPosition() {
		RecipeIngredientDTO dto = RecipeIngredientDTO.builder().oid(UUID.randomUUID()).recipeOid(UUID.randomUUID())
				.foodOid(UUID.randomUUID()).preparationState("RAW").unit("GRAM").amount(new BigDecimal("250.00"))
				.version(2).build();

		RecipeIngredient entity = mapper.toEntity(dto);

		assertThat(entity.getOid()).isEqualTo(dto.getOid());
		assertThat(entity.getFoodOid()).isEqualTo(dto.getFoodOid());
		assertThat(entity.getPreparationState()).isEqualTo("RAW");
		assertThat(entity.getUnit()).isEqualTo("GRAM");
		assertThat(entity.getAmount()).isEqualByComparingTo("250");
		assertThat(entity.getVersion()).isEqualTo(2);
		assertThat(entity.getRecipe()).isNull();
		assertThat(entity.getPosition()).isNull();
	}

	@Test
	void shouldMapIngredientWithoutRecipe() {
		assertThat(mapper.toDto(new RecipeIngredient()).getRecipeOid()).isNull();
	}

	@Test
	void shouldReturnNullWhenIngredientIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}
}
