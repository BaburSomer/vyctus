package com.vyctus;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.vyctus.config.PostgresTestConfiguration;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
class VyctusApplicationTests {

	@Test
	void contextLoads() {
	}

}
