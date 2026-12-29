/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.validation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.vyctus.common.api.exception.InvalidValueException;

class ValueRangeTest {

	private static final ValueRange WEIGHT = ValueRange.between("0.01", "1000", "kg");

	@ParameterizedTest
	@ValueSource(strings = { "0.01", "72.5", "1000", "1000.00" })
	void shouldAcceptValueInRange(String value) {
		assertThatCode(() -> WEIGHT.require("weight", new BigDecimal(value))).doesNotThrowAnyException();
	}

	@ParameterizedTest
	@CsvSource({ "-70, too small", "0, too small", "0.009, too small", "1000.01, too large", "123456, too large" })
	void shouldRejectValueOutOfRangeWithFullExplanation(String value, String problem) {
		InvalidValueException thrown = catchThrowableOfType(InvalidValueException.class,
				() -> WEIGHT.require("weight", new BigDecimal(value)));

		assertThat(thrown).isInstanceOf(IllegalArgumentException.class)
				.hasMessage("Invalid weight: the value is " + problem + ", it must be between 0.01 and 1000 kg");
		assertThat(thrown.getField()).isEqualTo("weight");
		assertThat(thrown.getReason()).isEqualTo("the value is " + problem + ", it must be between 0.01 and 1000 kg");
	}

	@Test
	void shouldNotShowRejectedValueInMessage() {
		InvalidValueException thrown = catchThrowableOfType(InvalidValueException.class,
				() -> WEIGHT.require("weight", new BigDecimal("4711.5")));

		assertThat(thrown.getMessage()).doesNotContain("4711.5");
	}

	@Test
	void shouldRejectMissingValue() {
		InvalidValueException thrown = catchThrowableOfType(InvalidValueException.class,
				() -> WEIGHT.require("weight", null));

		assertThat(thrown).hasMessage("Invalid weight: the value is missing, it must be between 0.01 and 1000 kg");
	}

	@Test
	void shouldAcceptMissingOptionalValueButCheckGivenOne() {
		assertThatCode(() -> WEIGHT.requireIfPresent("weight", null)).doesNotThrowAnyException();
		assertThat(catchThrowableOfType(InvalidValueException.class,
				() -> WEIGHT.requireIfPresent("weight", BigDecimal.ZERO))).hasMessageContaining("too small");
	}

	@Test
	void shouldExplainRangeWithoutUnitAndWithoutMaximum() {
		assertThat(catchThrowableOfType(InvalidValueException.class,
				() -> ValueRange.between("0.01", "9999.99").require("amount", BigDecimal.ZERO)))
				.hasMessage("Invalid amount: the value is too small, it must be between 0.01 and 9999.99");
		assertThat(catchThrowableOfType(InvalidValueException.class,
				() -> ValueRange.atLeast("0").require("amount", new BigDecimal("-1"))))
				.hasMessage("Invalid amount: the value is too small, it must be at least 0");
		assertThatCode(() -> ValueRange.atLeast("0").require("amount", new BigDecimal("1E+20"))).doesNotThrowAnyException();
	}
}
