/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Seed data and constraints of the auth schema (GitHub issue #71). */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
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
}
