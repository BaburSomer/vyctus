/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.version;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.dao.OptimisticLockingFailureException;

import com.vyctus.common.api.exception.StaleVersionException;

class VersionCheckTest {

	private static final UUID OID = UUID.randomUUID();

	@Test
	void shouldAcceptCurrentVersion() {
		// Above 127, so that a comparison of Integer references would fail.
		assertThatCode(() -> VersionCheck.requireCurrent(OID, Integer.valueOf(1000), Integer.valueOf(1000)))
				.doesNotThrowAnyException();
	}

	@Test
	void shouldThrowStaleVersionExceptionWhenVersionIsOutdated() {
		StaleVersionException thrown = catchThrowableOfType(StaleVersionException.class,
				() -> VersionCheck.requireCurrent(OID, 1, 2));

		assertThat(thrown).isInstanceOf(OptimisticLockingFailureException.class)
				.hasMessage("Outdated version for " + OID + ": given 1, current 2");
		assertThat(thrown.getOid()).isEqualTo(OID);
		assertThat(thrown.getGivenVersion()).isEqualTo(1);
		assertThat(thrown.getCurrentVersion()).isEqualTo(2);
	}

	@Test
	void shouldThrowStaleVersionExceptionWhenVersionIsMissing() {
		StaleVersionException thrown = catchThrowableOfType(StaleVersionException.class,
				() -> VersionCheck.requireCurrent(OID, null, 2));

		assertThat(thrown).hasMessage("Missing version for " + OID + ": current 2");
		assertThat(thrown.getGivenVersion()).isNull();
	}
}
