/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.math.BigDecimal;
import java.sql.Date;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.repository.UserRepository;

/**
 * PostgreSQL adds the values of the row to a constraint error; they must reach neither the log nor the exception (#75).
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
@ExtendWith(OutputCaptureExtension.class)
class DatabaseErrorLoggingTest {

	private static final String EMAIL = "ada.lovelace@example.com";

	@Autowired
	private UserRepository repo;

	@Test
	void shouldLogConstraintButNoValuesWhenRowIsRejected(CapturedOutput output) {
		repo.saveAndFlush(newUser("AdaLovelace"));

		Throwable error = catchThrowable(() -> repo.saveAndFlush(newUser("AdaLovelace2")));

		assertThat(error).isInstanceOf(DataIntegrityViolationException.class).hasMessageContaining("users_email")
				.hasMessageNotContaining(EMAIL);
		assertThat(output.getAll()).contains("users_email").doesNotContain(EMAIL);
	}

	private static User newUser(String username) {
		return User.builder().firstName("Ada").lastName("Lovelace").username(username).email(EMAIL)
				.birthDate(Date.valueOf("1990-01-01")).height(new BigDecimal("170")).createdBy("test").build();
	}
}
