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

import com.vyctus.auth.api.model.EnergyUnit;
import com.vyctus.auth.api.model.MeasurementSystem;
import com.vyctus.auth.api.exception.UnknownUserException;
import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.config.PostgresTestConfiguration;

import jakarta.persistence.EntityManager;

/**
 * Inserts and read-change-write round trips through the real services and PostgreSQL (GitHub issues #69 and #70).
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

	@Test
	void shouldReturnStoredVersionAfterUserUpdateAndPatch() {
		UserDTO dto = userService.insert(newUser("Ada"));
		flushAndClear();

		dto.setFirstName("Grace");
		UserDTO updated = userService.update(dto.getOid(), dto).orElseThrow();
		flushAndClear();
		assertThat(updated.getVersion()).isEqualTo(userService.findUserByOid(dto.getOid()).orElseThrow().getVersion())
				.isGreaterThan(dto.getVersion());
		flushAndClear();

		updated.setFirstName("Joan");
		UserDTO patched = userService.patchByOid(dto.getOid(), updated).orElseThrow();
		flushAndClear();
		UserDTO found = userService.findUserByOid(dto.getOid()).orElseThrow();
		assertThat(patched.getVersion()).isEqualTo(found.getVersion()).isGreaterThan(updated.getVersion());
		assertThat(found.getFirstName()).isEqualTo("Joan");
	}

	@Test
	void shouldRejectUserUpdateFromOutdatedCopy() {
		UserDTO inserted = userService.insert(newUser("Ada"));
		flushAndClear();
		UserDTO mine = userService.findUserByOid(inserted.getOid()).orElseThrow();
		UserDTO theirs = userService.findUserByOid(inserted.getOid()).orElseThrow();
		flushAndClear();
		theirs.setFirstName("Edith");
		userService.update(theirs.getOid(), theirs);
		flushAndClear();
		mine.setFirstName("Grace");

		assertThatThrownBy(() -> userService.update(mine.getOid(), mine)).isInstanceOf(StaleVersionException.class);
		flushAndClear();

		assertThat(userService.findUserByOid(mine.getOid()).orElseThrow().getFirstName()).isEqualTo("Edith");
	}

	@Test
	void shouldReturnStoredVersionAfterRoleUpdateAndPatch() {
		RoleDTO dto = roleService.insert(newRole("AUDITOR"));
		flushAndClear();

		dto.setName("AUDITOR_A");
		RoleDTO updated = roleService.update(dto.getOid(), dto).orElseThrow();
		flushAndClear();
		assertThat(updated.getVersion()).isEqualTo(roleService.findRoleByOid(dto.getOid()).orElseThrow().getVersion())
				.isGreaterThan(dto.getVersion());
		flushAndClear();

		updated.setName("AUDITOR_B");
		RoleDTO patched = roleService.patchByOid(dto.getOid(), updated).orElseThrow();
		flushAndClear();
		RoleDTO found = roleService.findRoleByOid(dto.getOid()).orElseThrow();
		assertThat(patched.getVersion()).isEqualTo(found.getVersion()).isGreaterThan(updated.getVersion());
		assertThat(found.getName()).isEqualTo("AUDITOR_B");
	}

	@Test
	void shouldRejectRoleUpdateFromOutdatedCopy() {
		RoleDTO inserted = roleService.insert(newRole("AUDITOR"));
		flushAndClear();
		RoleDTO mine = roleService.findRoleByOid(inserted.getOid()).orElseThrow();
		RoleDTO theirs = roleService.findRoleByOid(inserted.getOid()).orElseThrow();
		flushAndClear();
		theirs.setName("AUDITOR_C");
		roleService.update(theirs.getOid(), theirs);
		flushAndClear();
		mine.setName("AUDITOR_A");

		assertThatThrownBy(() -> roleService.update(mine.getOid(), mine)).isInstanceOf(StaleVersionException.class);
		flushAndClear();

		assertThat(roleService.findRoleByOid(mine.getOid()).orElseThrow().getName()).isEqualTo("AUDITOR_C");
	}

	@Test
	void shouldReturnStoredVersionAfterUserPreferenceUpdateAndPatch() {
		UserPreferenceDTO dto = userPreferenceService.insert(newPreference(userService.insert(newUser("Ada"))));
		flushAndClear();

		dto.setTimezone("Europe/Berlin");
		UserPreferenceDTO updated = userPreferenceService.update(dto.getOid(), dto).orElseThrow();
		flushAndClear();
		assertThat(updated.getVersion()).isEqualTo(userPreferenceService.findUserPreferenceByOid(dto.getOid()).orElseThrow().getVersion())
				.isGreaterThan(dto.getVersion());
		flushAndClear();

		updated.setTimezone("Europe/Paris");
		UserPreferenceDTO patched = userPreferenceService.patchByOid(dto.getOid(), updated).orElseThrow();
		flushAndClear();
		UserPreferenceDTO found = userPreferenceService.findUserPreferenceByOid(dto.getOid()).orElseThrow();
		assertThat(patched.getVersion()).isEqualTo(found.getVersion()).isGreaterThan(updated.getVersion());
		assertThat(found.getTimezone()).isEqualTo("Europe/Paris");
	}

	@Test
	void shouldRejectUserPreferenceUpdateFromOutdatedCopy() {
		UserPreferenceDTO inserted = userPreferenceService.insert(newPreference(userService.insert(newUser("Ada"))));
		flushAndClear();
		UserPreferenceDTO mine = userPreferenceService.findUserPreferenceByOid(inserted.getOid()).orElseThrow();
		UserPreferenceDTO theirs = userPreferenceService.findUserPreferenceByOid(inserted.getOid()).orElseThrow();
		flushAndClear();
		theirs.setTimezone("Europe/Rome");
		userPreferenceService.update(theirs.getOid(), theirs);
		flushAndClear();
		mine.setTimezone("Europe/Berlin");

		assertThatThrownBy(() -> userPreferenceService.update(mine.getOid(), mine)).isInstanceOf(StaleVersionException.class);
		flushAndClear();

		assertThat(userPreferenceService.findUserPreferenceByOid(mine.getOid()).orElseThrow().getTimezone()).isEqualTo("Europe/Rome");
	}

	@Test
	void shouldInsertUsersWithSameNameUnderDifferentUsernames() {
		UserDTO first = userService.insert(newUser("Ada"));
		UserDTO second = userService.insert(newUser("Ada"));
		flushAndClear();

		assertThat(userService.findUserByOid(first.getOid()).orElseThrow().getUsername()).isEqualTo("AdaRoundtrip");
		assertThat(userService.findUserByOid(second.getOid()).orElseThrow().getUsername()).isEqualTo("AdaRoundtrip2");
	}

	@Test
	void shouldRaiseVersionOnceWhenPatchGeneratesUsername() {
		UserDTO user = userService.insert(newUser("Ada"));
		flushAndClear();
		em.createQuery("UPDATE User u SET u.username = null, u.email = null WHERE u.oid = :oid")
				.setParameter("oid", user.getOid()).executeUpdate();
		UserDTO input = new UserDTO();
		input.setVersion(user.getVersion());
		input.setFirstName("Grace");

		UserDTO patched = userService.patchByOid(user.getOid(), input).orElseThrow();

		assertThat(patched.getUsername()).isEqualTo("GraceRoundtrip");
		assertThat(patched.getEmail()).isNull();
		assertThat(patched.getVersion()).isEqualTo(user.getVersion() + 1);
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}

	private static UserDTO newUser(String firstName) {
		UserDTO dto = new UserDTO();
		dto.setFirstName(firstName);
		dto.setLastName("Roundtrip");
		dto.setEmail(UUID.randomUUID() + "@example.com");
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
				.measurementSystem(MeasurementSystem.METRIC).energyUnit(EnergyUnit.KCAL).build();
	}
}
