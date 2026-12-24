/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.internal.entity.FoodCategory;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class FoodCategoryRepositoryTest {

	@Autowired
	private FoodCategoryRepository repo;

	@Test
	void shouldFindAllSeededFoodCategorys() {
		assertThat(repo.findAll()).extracting(FoodCategory::getName).containsExactlyInAnyOrder("FRUITS", "VEGETABLES", "MEAT_POULTRY", "FISH_SEAFOOD", "DAIRY_ALTERNATIVES", "EGGS",
				"GRAINS_CEREALS", "PASTA_NOODLES", "LEGUMES", "NUTS_SEEDS", "OILS_FATS", "HERBS_SPICES");
	}

	@Test
	void shouldFindSeededFoodCategoryById() {
		Optional<FoodCategory> read = repo.findById("LEGUMES");

		assertThat(read).isPresent();
		assertThat(read.orElseThrow().getDescription()).isEqualTo("DESCR_LEGUMES");
	}

	@Test
	void shouldReturnEmptyWhenFoodCategoryDoesNotExist() {
		assertThat(repo.findById("SWEETS")).isEmpty();
	}

}
