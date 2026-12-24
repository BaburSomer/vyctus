/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.internal.entity.UnitType;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class UnitTypeRepositoryTest {

	@Autowired
	private UnitTypeRepository repo;

	@Test
	void shouldFindAllSeededUnitTypes() {
		List<UnitType> unitTypes = repo.findAll();

		assertThat(unitTypes).extracting(UnitType::getName)
				.containsExactlyInAnyOrder("MASS", "VOLUME", "COUNT", "SERVING");
	}

	@Test
	void shouldFindSeededUnitTypeById() {
		Optional<UnitType> read = repo.findById("VOLUME");

		assertThat(read).isPresent();
		assertThat(read.orElseThrow().getDescription()).isEqualTo("DESCR_VOLUME");
	}

	@Test
	void shouldReturnEmptyWhenUnitTypeDoesNotExist() {
		assertThat(repo.findById("ENERGY")).isEmpty();
	}

}
