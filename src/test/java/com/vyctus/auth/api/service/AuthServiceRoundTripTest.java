/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.config.PostgresTestConfiguration;

import jakarta.persistence.EntityManager;

/**
 * Inserts and read-change-write round trips through the real services and PostgreSQL (GitHub issue #69).
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class AuthServiceRoundTripTest {

	@Autowired
	private UserService userService;

	@Autowired
	private UserPreferenceService userPreferenceService;

	@Autowired
	private EntityManager em;

	@Test
	void shouldInsertUserPreferenceForExistingUser() {
		UserDTO user = userService.insert(newUser("Ada"));
		flushAndClear();

		UserPreferenceDTO inserted = userPreferenceService.insert(newPreference(user));
		flushAndClear();

		UserPreferenceDTO found = userPreferenceService.findUserPreferenceByOid(inserted.getOid()).orElseThrow();
		assertThat(found.getUserOid()).isEqualTo(user.getOid());
		assertThat(found.getLocaleId()).isEqualTo("tr");
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}

	private static UserDTO newUser(String firstName) {
		UserDTO dto = new UserDTO();
		dto.setFirstName(firstName);
		dto.setLastName("Roundtrip");
		dto.setBirthDate(Date.valueOf(LocalDate.of(1990, 1, 1)));
		dto.setHeight(new BigDecimal("170.0"));
		return dto;
	}

	private static UserPreferenceDTO newPreference(UserDTO user) {
		return UserPreferenceDTO.builder().userOid(user.getOid()).localeId("tr").timezone("Europe/Istanbul")
				.measurementSystem("METRIC").energyUnit("KCAL").build();
	}
}
