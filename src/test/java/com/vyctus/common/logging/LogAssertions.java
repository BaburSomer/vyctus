/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.logging;

import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;

/**
 * Checks the log lines of one class (#75).
 */
public final class LogAssertions {

	private LogAssertions() {
	}

	/** The class logged exactly this line. */
	public static void assertOnlyLogged(CapturedOutput output, Class<?> logger, LogLevel level, String message) {
		assertThat(output.getAll().lines().filter(line -> line.contains(logger.getSimpleName()))).singleElement()
				.asString().contains(level.name()).endsWith(message);
	}

	/** The class logged this line, perhaps among others. */
	public static void assertLogged(CapturedOutput output, Class<?> logger, LogLevel level, String message) {
		assertThat(output.getAll().lines()).anyMatch(line -> line.contains(logger.getSimpleName())
				&& line.contains(level.name()) && line.endsWith(message));
	}

	public static void assertNothingLogged(CapturedOutput output, Class<?> logger) {
		assertThat(output.getAll().lines()).noneMatch(line -> line.contains(logger.getSimpleName()));
	}
}
