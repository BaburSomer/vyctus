/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.event.UserDeletedEvent;
import com.vyctus.auth.api.service.RoleService;
import com.vyctus.config.PostgresTestConfiguration;

/**
 * The aspect is active in the application, for a real service and a real listener.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class MethodLoggingWiringTest {

	private static final String LOGGER = "com.vyctus";

	@Autowired
	private LoggingSystem loggingSystem;

	@Autowired
	private RoleService roleService;

	@Autowired
	private ApplicationEventPublisher eventPublisher;

	@BeforeEach
	void setUp() {
		loggingSystem.setLogLevel(LOGGER, LogLevel.DEBUG);
	}

	@AfterEach
	void tearDown() {
		loggingSystem.setLogLevel(LOGGER, LogLevel.INFO);
	}

	@Test
	void shouldLogMethodsOfServices(CapturedOutput output) {
		roleService.listRoles();

		assertThat(output.getAll()).contains("entering listRoles", "exiting listRoles");
	}

	@Test
	@Transactional
	void shouldLogMethodsOfListeners(CapturedOutput output) {
		eventPublisher.publishEvent(new UserDeletedEvent(UUID.randomUUID()));

		assertThat(output.getAll()).contains("entering onUserDeleted", "exiting onUserDeleted");
	}
}
