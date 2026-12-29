/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

/** The repository is public: no credentials in application.properties, not even in a comment (GitHub issue #71). */
class ApplicationPropertiesTest {

	@Test
	void shouldNotContainDatabasePassword() throws IOException {
		String properties = new ClassPathResource("application.properties").getContentAsString(StandardCharsets.UTF_8);

		assertThat(properties.lines()).noneMatch(line -> line.matches("(?i).*password\\s*[=:].*"));
	}
}
