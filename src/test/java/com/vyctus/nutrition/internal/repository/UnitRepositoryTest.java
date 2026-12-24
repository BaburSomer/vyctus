/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.nutrition.internal.entity.Unit;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class UnitRepositoryTest {

	@Autowired
	private UnitRepository repo;

	@Test
	void shouldFindAllSeededUnits() {
		assertThat(repo.findAll()).hasSize(15);
	}

	@Test
	void shouldFindSeededUnitById() {
		Optional<Unit> read = repo.findById("TABLESPOON");

		assertThat(read).isPresent();
		assertThat(read.orElseThrow().getUnitType()).isEqualTo("VOLUME");
		assertThat(read.orElseThrow().getToBaseFactor()).isEqualByComparingTo("15");
	}

	@Test
	void shouldRetrieveUnitsForUnitTypeOrderedByBaseFactor() {
		List<Unit> units = repo.retrieveUnitsForUnitType("VOLUME");

		assertThat(units).extracting(Unit::getName).containsExactly(
				"MILLILITER", "TEASPOON", "TABLESPOON", "TEA_GLASS", "WATER_GLASS", "CUP", "LITER");
	}

	@Test
	void shouldRetrieveUnitsWithoutBaseFactorOrderedByName() {
		List<Unit> units = repo.retrieveUnitsForUnitType("SERVING");

		assertThat(units).extracting(Unit::getName).containsExactly("BOWL", "PLATE", "PORTION");
	}

	@Test
	void shouldRetrieveNoUnitsForUnknownUnitType() {
		assertThat(repo.retrieveUnitsForUnitType("ENERGY")).isEmpty();
	}

	@Test
	void shouldSaveUnit() {
		repo.saveAndFlush(Unit.builder().name("OUNCE").description("DESCR_OUNCE").unitType("MASS")
				.toBaseFactor(new BigDecimal("28.349523")).enabled(true).build());

		assertThat(repo.retrieveUnitsForUnitType("MASS")).extracting(Unit::getName)
				.containsExactly("MILLIGRAM", "GRAM", "OUNCE", "KILOGRAM");
	}

	@Test
	void shouldRejectUnitWithUnknownUnitType() {
		Unit unit = Unit.builder().name("KILOJOULE").description("DESCR_KILOJOULE").unitType("ENERGY").enabled(true).build();

		assertThatThrownBy(() -> repo.saveAndFlush(unit)).isInstanceOf(DataIntegrityViolationException.class);
	}

}
