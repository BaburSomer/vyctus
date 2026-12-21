/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.internal.entity.MealType;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class MealTypeRepositoryTest {

	@Autowired
	private MealTypeRepository repo;

	@Test
	void shouldFindAllSeededMealTypes() {
		List<MealType> mealTypes = repo.findAll();

		assertThat(mealTypes).extracting(MealType::getName)
				.containsExactlyInAnyOrder("BREAKFAST", "LUNCH", "DINNER", "SNACK");
	}

	@Test
	void shouldFindSeededMealTypeById() {
		Optional<MealType> read = repo.findById("BREAKFAST");

		assertThat(read).isPresent();
		assertThat(read.orElseThrow().getDescription()).isEqualTo("DESCR_BREAKFAST");
	}

	@Test
	void shouldReturnEmptyWhenMealTypeDoesNotExist() {
		assertThat(repo.findById("BRUNCH")).isEmpty();
	}

	@Test
	void shouldSaveMealType() {
		repo.saveAndFlush(MealType.builder().name("BRUNCH").description("DESCR_BRUNCH").build());

		assertThat(repo.findById("BRUNCH")).isPresent();
	}

}
