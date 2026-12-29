/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/** Seed data and constraints of the auth schema (GitHub issues #71, #72 and #78). */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@Transactional
class AuthMigrationTest {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void shouldSeedUserHeightsInCentimetres() {
		// 'ADMIN' is the created_by of the seed rows; the administrator has no height (0)
		List<BigDecimal> heights = jdbcTemplate.queryForList(
				"SELECT height FROM auth.users WHERE created_by = 'ADMIN' AND height <> 0 ORDER BY height", BigDecimal.class);

		assertThat(heights).containsExactly(new BigDecimal("163.00"), new BigDecimal("168.00"));
	}

	@Test
	void shouldSeedFictionalUsers() {
		List<String> users = jdbcTemplate.queryForList("""
				SELECT first_name || ' ' || last_name || ' ' || to_char(birthdate, 'YYYY-MM-DD') FROM auth.users
				WHERE created_by = 'ADMIN' AND height <> 0 ORDER BY first_name
				""", String.class);

		// Compared as a boolean: a failure message would print the stored names and dates into the public CI log
		assertThat(users.equals(List.of("Ada Example 1980-01-15", "Grace Example 1985-03-02")))
				.as("the seed users are the fictional ones").isTrue();
	}

	@Test
	void shouldStorePreferenceValuesInUpperCase() {
		assertThat(seededPreferenceValues("measurement_system")).containsExactlyInAnyOrder("METRIC", "IMPERIAL");
		assertThat(seededPreferenceValues("energy_unit")).containsExactlyInAnyOrder("KCAL", "KJ");
	}

	@Test
	void shouldRejectUnknownMeasurementSystem() {
		assertThatThrownBy(() -> jdbcTemplate.update("UPDATE auth.user_preferences SET measurement_system = 'metric'"))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("chk_user_preferences_measurement_system");
	}

	@Test
	void shouldRejectUnknownEnergyUnit() {
		assertThatThrownBy(() -> jdbcTemplate.update("UPDATE auth.user_preferences SET energy_unit = 'JOULE'"))
				.isInstanceOf(DataIntegrityViolationException.class)
				.hasMessageContaining("chk_user_preferences_energy_unit");
	}

	@Test
	void shouldAllowUsersWithSameName() {
		insertUser("Ada", null, null);
		insertUser("Ada", null, null);

		assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM auth.users WHERE last_name = 'Migration'",
				Integer.class)).isEqualTo(2);
	}

	@Test
	void shouldLeaveUsernameAndEmailOfSeededUsersEmpty() {
		assertThat(jdbcTemplate.queryForObject("""
				SELECT count(*) FROM auth.users
				WHERE created_by = 'ADMIN' AND (email IS NOT NULL OR username IS NOT NULL OR middle_name IS NOT NULL)
				""", Integer.class)).isZero();
	}

	@Test
	void shouldRejectUsernameThatDiffersOnlyInCase() {
		insertUser("Ada", "ÇiğdemA", null);

		assertThatThrownBy(() -> insertUser("Grace", "çiğdema", null))
				.isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("idx_users_username");
	}

	@Test
	void shouldRejectEmailThatDiffersOnlyInCase() {
		insertUser("Ada", null, "Info@example.com");

		assertThatThrownBy(() -> insertUser("Grace", null, "info@EXAMPLE.com"))
				.isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("idx_users_email");
	}

	private void insertUser(String firstName, String username, String email) {
		jdbcTemplate.update("""
				INSERT INTO auth.users (first_name, last_name, birthdate, height, created_by, version, username, email)
				VALUES (?, 'Migration', DATE '1990-01-01', 170, 'The Tester', 0, ?, ?)
				""", firstName, username, email);
	}

	private List<String> seededPreferenceValues(String column) {
		return jdbcTemplate.queryForList(
				"SELECT DISTINCT " + column + " FROM auth.user_preferences WHERE created_by = 'ADMIN'", String.class);
	}
}
