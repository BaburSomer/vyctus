/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.Environment;

/**
 * Log levels of the default configuration and of the profile dev (#75). Reads the properties only: the levels of a
 * running logging system are shared by all tests.
 */
class LoggingConfigurationTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
			.withInitializer(new ConfigDataApplicationContextInitializer());

	@Test
	void shouldLogChangesButNoDetailsByDefault() {
		runner.run(context -> {
			Environment environment = context.getEnvironment();
			assertThat(environment.getProperty("logging.level.com.vyctus")).isEqualToIgnoringCase("info");
			assertThat(environment.getProperty("logging.level.org.hibernate.SQL")).isNull();
			assertThat(environment.getProperty("logging.level.org.flywaydb")).isNull();
			assertThat(environment.getProperty("spring.jpa.show-sql", Boolean.class, false)).isFalse();
		});
	}

	@Test
	void shouldLogDetailsInProfileDev() {
		runner.withPropertyValues("spring.profiles.active=dev").run(context -> {
			Environment environment = context.getEnvironment();
			assertThat(environment.getProperty("logging.level.com.vyctus")).isEqualToIgnoringCase("debug");
			assertThat(environment.getProperty("logging.level.org.hibernate.SQL")).isEqualToIgnoringCase("debug");
			assertThat(environment.getProperty("logging.level.org.flywaydb")).isEqualToIgnoringCase("debug");
			assertThat(environment.getProperty("spring.jpa.show-sql", Boolean.class, false)).isFalse();
		});
	}
}
