/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.exception.UnknownUserException;
import com.vyctus.auth.api.model.RoleDTO;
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
	private RoleService roleService;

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

	@Test
	void shouldInsertUserWithNewOidWhenDtoCarriesUnknownOid() {
		UserDTO dto = newUser("Ada");
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		UserDTO inserted = userService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(userService.findUserByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertUserWithNewOidWhenDtoCarriesOidAndVersionOfExistingUser() {
		UserDTO existing = userService.insert(newUser("Ada"));
		flushAndClear();
		UserDTO dto = newUser("Grace");
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		UserDTO inserted = userService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(userService.findUserByOid(existing.getOid()).orElseThrow().getFirstName()).isEqualTo("Ada");
		assertThat(userService.findUserByOid(inserted.getOid()).orElseThrow().getFirstName()).isEqualTo("Grace");
	}

	@Test
	void shouldInsertRoleWithNewOidWhenDtoCarriesUnknownOid() {
		RoleDTO dto = newRole("AUDITOR");
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		RoleDTO inserted = roleService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(roleService.findRoleByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertRoleWithNewOidWhenDtoCarriesOidAndVersionOfExistingRole() {
		RoleDTO existing = roleService.insert(newRole("AUDITOR"));
		flushAndClear();
		RoleDTO dto = newRole("CHIEF_AUDITOR");
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		RoleDTO inserted = roleService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(roleService.findRoleByOid(existing.getOid()).orElseThrow().getName()).isEqualTo("AUDITOR");
		assertThat(roleService.findRoleByOid(inserted.getOid()).orElseThrow().getName()).isEqualTo("CHIEF_AUDITOR");
	}

	@Test
	void shouldInsertUserPreferenceWithNewOidWhenDtoCarriesUnknownOid() {
		UserDTO user = userService.insert(newUser("Ada"));
		flushAndClear();
		UserPreferenceDTO dto = newPreference(user);
		UUID givenOid = UUID.randomUUID();
		dto.setOid(givenOid);

		UserPreferenceDTO inserted = userPreferenceService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotNull().isNotEqualTo(givenOid);
		assertThat(userPreferenceService.findUserPreferenceByOid(inserted.getOid())).isPresent();
	}

	@Test
	void shouldInsertUserPreferenceWithNewOidWhenDtoCarriesOidAndVersionOfExistingPreference() {
		UserDTO user = userService.insert(newUser("Ada"));
		UserPreferenceDTO existing = userPreferenceService.insert(newPreference(user));
		flushAndClear();
		UserPreferenceDTO dto = newPreference(user);
		dto.setLocaleId("en");
		dto.setOid(existing.getOid());
		dto.setVersion(existing.getVersion());

		UserPreferenceDTO inserted = userPreferenceService.insert(dto);
		flushAndClear();

		assertThat(inserted.getOid()).isNotEqualTo(existing.getOid());
		assertThat(userPreferenceService.retrieveUserPreferencesForUser(user.getOid()))
				.extracting(UserPreferenceDTO::getLocaleId).containsExactlyInAnyOrder("tr", "en");
	}

	@Test
	void shouldThrowUnknownUserExceptionWhenInsertingUserPreferenceWithoutUserOid() {
		assertThatThrownBy(() -> userPreferenceService.insert(newPreference(new UserDTO())))
				.isInstanceOf(UnknownUserException.class);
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

	private static RoleDTO newRole(String name) {
		RoleDTO dto = new RoleDTO();
		dto.setName(name);
		dto.setDescription("Round trip test role");
		return dto;
	}

	private static UserPreferenceDTO newPreference(UserDTO user) {
		return UserPreferenceDTO.builder().userOid(user.getOid()).localeId("tr").timezone("Europe/Istanbul")
				.measurementSystem("METRIC").energyUnit("KCAL").build();
	}
}
