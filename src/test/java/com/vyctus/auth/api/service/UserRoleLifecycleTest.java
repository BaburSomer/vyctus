/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.exception.RoleInUseException;
import com.vyctus.auth.api.model.EnergyUnit;
import com.vyctus.auth.api.model.MeasurementSystem;
import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.config.PostgresTestConfiguration;

import jakarta.persistence.EntityManager;

/**
 * Assigning roles and deleting users and roles through the real services and PostgreSQL (GitHub issue #72).
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class UserRoleLifecycleTest {

	@Autowired
	private UserService userService;

	@Autowired
	private RoleService roleService;

	@Autowired
	private UserPreferenceService userPreferenceService;

	@Autowired
	private EntityManager em;

	private UserDTO user;
	private RoleDTO role;

	@BeforeEach
	void setUp() {
		UserDTO newUser = new UserDTO();
		newUser.setFirstName("Ada");
		newUser.setLastName("Lifecycle");
		newUser.setEmail("ada.lifecycle@example.com");
		newUser.setBirthDate(Date.valueOf(LocalDate.of(1990, 1, 1)));
		newUser.setHeight(new BigDecimal("170.0"));
		this.user = userService.insert(newUser);

		RoleDTO newRole = new RoleDTO();
		newRole.setName("LIFECYCLE");
		this.role = roleService.insert(newRole);
		flushAndClear();
	}

	@Test
	void shouldAssignAndRemoveRole() {
		assertThat(userService.assignRole(user.getOid(), role.getOid())).isTrue();
		flushAndClear();
		assertThat(userService.retrieveRolesForUser(user.getOid())).extracting(RoleDTO::getOid)
				.containsExactly(role.getOid());
		assertThat(userService.assignRole(user.getOid(), role.getOid())).isFalse();

		assertThat(userService.removeRole(user.getOid(), role.getOid())).isTrue();
		flushAndClear();
		assertThat(userService.retrieveRolesForUser(user.getOid())).isEmpty();
		assertThat(userService.removeRole(user.getOid(), role.getOid())).isFalse();
	}

	@Test
	void shouldShowRoleChangesInSameTransaction() {
		assertThat(userService.retrieveRolesForUser(user.getOid())).isEmpty();

		userService.assignRole(user.getOid(), role.getOid());
		assertThat(userService.retrieveRolesForUser(user.getOid())).hasSize(1);

		userService.removeRole(user.getOid(), role.getOid());
		assertThat(userService.retrieveRolesForUser(user.getOid())).isEmpty();
	}

	@Test
	void shouldShowUsersOfRoleChangesInSameTransaction() {
		assertThat(roleService.retrieveUsersForRole(role.getOid())).isEmpty();

		userService.assignRole(user.getOid(), role.getOid());
		assertThat(roleService.retrieveUsersForRole(role.getOid())).hasSize(1);

		userService.removeRole(user.getOid(), role.getOid());
		assertThat(roleService.retrieveUsersForRole(role.getOid())).isEmpty();

		userService.assignRole(user.getOid(), role.getOid());
		userService.deleteByOid(user.getOid());
		assertThat(roleService.retrieveUsersForRole(role.getOid())).isEmpty();
	}

	@Test
	void shouldKeepUserVersionWhenRoleIsAssigned() {
		userService.assignRole(user.getOid(), role.getOid());
		flushAndClear();

		assertThat(userService.findUserByOid(user.getOid()).orElseThrow().getVersion()).isEqualTo(user.getVersion());
	}

	@Test
	void shouldRejectDeletingAssignedRole() {
		userService.assignRole(user.getOid(), role.getOid());
		flushAndClear();

		assertThatThrownBy(() -> roleService.deleteByOid(role.getOid())).isInstanceOf(RoleInUseException.class);
		flushAndClear();

		assertThat(roleService.findRoleByOid(role.getOid())).isPresent();
		assertThat(userService.retrieveRolesForUser(user.getOid())).hasSize(1);
	}

	@Test
	void shouldDeleteRoleAfterRemovingAssignment() {
		userService.assignRole(user.getOid(), role.getOid());
		flushAndClear();
		userService.removeRole(user.getOid(), role.getOid());

		assertThat(roleService.deleteByOid(role.getOid())).isTrue();
		flushAndClear();

		assertThat(roleService.findRoleByOid(role.getOid())).isEmpty();
	}

	@Test
	void shouldDeleteUserWithRolesAndPreferences() {
		userService.assignRole(user.getOid(), role.getOid());
		userPreferenceService.insert(UserPreferenceDTO.builder().userOid(user.getOid()).localeId("tr")
				.measurementSystem(MeasurementSystem.METRIC).energyUnit(EnergyUnit.KCAL).build());
		flushAndClear();

		assertThat(userService.deleteByOid(user.getOid())).isTrue();
		flushAndClear();

		assertThat(userService.findUserByOid(user.getOid())).isEmpty();
		assertThat(userPreferenceService.retrieveUserPreferencesForUser(user.getOid())).isEmpty();
		assertThat(roleService.retrieveUsersForRole(role.getOid())).isEmpty();
	}

	private void flushAndClear() {
		em.flush();
		em.clear();
	}
}
