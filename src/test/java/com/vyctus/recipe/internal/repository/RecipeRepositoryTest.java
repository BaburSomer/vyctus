/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.recipe.internal.entity.Recipe;
import com.vyctus.recipe.internal.entity.RecipeIngredient;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class RecipeRepositoryTest {

	@Autowired
	private RecipeRepository repo;

	@Autowired
	private TestEntityManager em;

	@Test
	void shouldSaveRecipeWithIngredientsAndFindItById() {
		Recipe saved = repo.saveAndFlush(newRecipe("Lentil soup"));
		em.clear();

		Recipe found = repo.findById(saved.getOid()).orElseThrow();
		assertThat(found.getName()).isEqualTo("Lentil soup");
		assertThat(found.getIngredients()).hasSize(1);
	}

	@Test
	void shouldListEnabledRecipesOrderedByName() {
		repo.saveAndFlush(newRecipe("Rice pilaf"));
		repo.saveAndFlush(newRecipe("Lentil soup"));
		Recipe disabled = newRecipe("Menemen");
		disabled.setEnabled(false);
		repo.saveAndFlush(disabled);

		assertThat(repo.listEnabledRecipes()).extracting(Recipe::getName).containsExactly("Lentil soup", "Rice pilaf");
	}

	@Test
	void shouldRetrieveOidForName() {
		Recipe recipe = repo.saveAndFlush(newRecipe("Lentil soup"));

		assertThat(repo.retrieveOidForName("Lentil soup")).contains(recipe.getOid());
		assertThat(repo.retrieveOidForName("Rice pilaf")).isEmpty();
	}

	@ParameterizedTest
	@ValueSource(strings = { "İrmik Helvası", "irmik helvasi", "IRMIK HELVASI", "İRMİK HELVASI" })
	void shouldTreatSpellingsOfSameNameAsOneRecipe(String spelling) {
		Recipe recipe = repo.saveAndFlush(newRecipe("İrmik Helvası"));

		assertThat(repo.retrieveOidForName(spelling)).contains(recipe.getOid());
		assertThatThrownBy(() -> repo.saveAndFlush(newRecipe(spelling)))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldKeepOtherLettersApart() {
		repo.saveAndFlush(newRecipe("Kuru Fasulye"));

		assertThat(repo.retrieveOidForName("Kürü Fasulye")).isEmpty();
	}

	@Test
	void shouldTellWhetherVersionIsOutdated() {
		Recipe recipe = repo.saveAndFlush(newRecipe("Lentil soup"));

		assertThat(repo.isOutdated(recipe.getOid(), recipe.getVersion())).isFalse();
		assertThat(repo.isOutdated(recipe.getOid(), recipe.getVersion() + 1)).isTrue();
		assertThat(repo.isOutdated(UUID.randomUUID(), recipe.getVersion())).isTrue();
	}

	@Test
	void shouldRejectDuplicateRecipeName() {
		repo.saveAndFlush(newRecipe("Lentil soup"));

		assertThatThrownBy(() -> repo.saveAndFlush(newRecipe("Lentil soup")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	private static Recipe newRecipe(String name) {
		Recipe recipe = Recipe.builder().name(name).servings(4).build();
		recipe.addIngredient(RecipeIngredient.builder().foodOid(UUID.randomUUID()).position(0).preparationState("RAW")
				.unit("GRAM").amount(new BigDecimal("250.00")).build());
		return recipe;
	}
}
