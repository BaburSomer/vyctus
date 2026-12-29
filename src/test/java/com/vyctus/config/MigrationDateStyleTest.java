/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * In the application Flyway borrows its connections from the pool: the date style of the migrations must not stay on
 * them (GitHub issue #71). Migrates an own empty database over one connection and looks at that connection.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class MigrationDateStyleTest {

	private static final String DATABASE = "date_style_check";

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private Flyway flyway;

	@Autowired
	private PostgreSQLContainer postgres;

	@BeforeEach
	void createDatabase() {
		jdbcTemplate.execute("CREATE DATABASE " + DATABASE);
	}

	@AfterEach
	void dropDatabase() {
		jdbcTemplate.execute("DROP DATABASE " + DATABASE + " WITH (FORCE)");
	}

	@Test
	void shouldKeepDateStyleOfConnectionAfterMigration() {
		String url = postgres.getJdbcUrl().replace("/" + postgres.getDatabaseName(), "/" + DATABASE);
		SingleConnectionDataSource connection = new SingleConnectionDataSource(url, postgres.getUsername(),
				postgres.getPassword(), true);

		try {
			int migrations = Flyway.configure().configuration(flyway.getConfiguration()).dataSource(connection).load()
					.migrate().migrationsExecuted;

			assertThat(migrations).isPositive();
			assertThat(new JdbcTemplate(connection).queryForObject("SHOW datestyle", String.class)).isEqualTo("ISO, MDY");
		} finally {
			connection.destroy();
		}
	}
}
