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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.config.PostgresTestConfiguration;

/**
 * Two real transactions that both read the current version: the check of the service passes in both, so the
 * version column has to stop the second one (GitHub issue #70). Not transactional; removes its own data.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
class ConcurrentUpdateTest {

	@Autowired
	private UserService userService;

	@Autowired
	private PlatformTransactionManager transactionManager;

	private UserDTO inserted;

	@BeforeEach
	void setUp() {
		UserDTO dto = new UserDTO();
		dto.setFirstName("Ada");
		dto.setLastName("Concurrent");
		dto.setEmail("ada.concurrent@example.com");
		dto.setBirthDate(Date.valueOf("1990-01-01"));
		dto.setHeight(new BigDecimal("170.0"));
		this.inserted = userService.insert(dto);
	}

	@AfterEach
	void tearDown() {
		userService.deleteByOid(inserted.getOid());
	}

	@Test
	void shouldRejectSecondOfTwoSimultaneousUpdates() {
		TransactionTemplate second = new TransactionTemplate(transactionManager);
		TransactionTemplate first = new TransactionTemplate(transactionManager);
		first.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

		second.executeWithoutResult(status -> {
			UserDTO mine = userService.findUserByOid(inserted.getOid()).orElseThrow();
			first.executeWithoutResult(other -> {
				UserDTO theirs = userService.findUserByOid(inserted.getOid()).orElseThrow();
				theirs.setFirstName("Grace");
				userService.update(theirs.getOid(), theirs);
			});
			mine.setFirstName("Joan");

			assertThatThrownBy(() -> userService.update(mine.getOid(), mine))
					.isInstanceOf(OptimisticLockingFailureException.class);
			status.setRollbackOnly();
		});

		assertThat(userService.findUserByOid(inserted.getOid()).orElseThrow().getFirstName()).isEqualTo("Grace");
	}
}
