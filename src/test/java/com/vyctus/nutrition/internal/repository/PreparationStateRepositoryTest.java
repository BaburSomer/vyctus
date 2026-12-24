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
import com.vyctus.nutrition.internal.entity.PreparationState;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class PreparationStateRepositoryTest {

	@Autowired
	private PreparationStateRepository repo;

	@Test
	void shouldFindAllSeededPreparationStates() {
		assertThat(repo.findAll()).extracting(PreparationState::getName).containsExactlyInAnyOrder("RAW", "BOILED", "GRILLED", "FRIED", "BAKED", "DRIED");
	}

	@Test
	void shouldFindSeededPreparationStateById() {
		Optional<PreparationState> read = repo.findById("GRILLED");

		assertThat(read).isPresent();
		assertThat(read.orElseThrow().getDescription()).isEqualTo("DESCR_GRILLED");
	}

	@Test
	void shouldReturnEmptyWhenPreparationStateDoesNotExist() {
		assertThat(repo.findById("STEAMED")).isEmpty();
	}

}
