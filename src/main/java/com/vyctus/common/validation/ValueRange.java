/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.validation;

import java.math.BigDecimal;

import com.vyctus.common.api.exception.InvalidValueException;

/**
 * The allowed range of a value, both limits included (#73).
 */
public final class ValueRange {

	private final BigDecimal min;
	private final BigDecimal max;
	private final String     description;

	private ValueRange(BigDecimal min, BigDecimal max, String description) {
		this.min         = min;
		this.max         = max;
		this.description = description;
	}

	public static ValueRange between(String min, String max) {
		return new ValueRange(new BigDecimal(min), new BigDecimal(max), "between " + min + " and " + max);
	}

	public static ValueRange between(String min, String max, String unit) {
		return new ValueRange(new BigDecimal(min), new BigDecimal(max), "between " + min + " and " + max + " " + unit);
	}

	public static ValueRange atLeast(String min) {
		return new ValueRange(new BigDecimal(min), null, "at least " + min);
	}

	/** Throws an InvalidValueException when the value is missing or outside this range. */
	public void require(String field, BigDecimal value) {
		if (value == null) {
			throw invalid(field, "missing");
		}
		if (value.compareTo(min) < 0) {
			throw invalid(field, "too small");
		}
		if (max != null && value.compareTo(max) > 0) {
			throw invalid(field, "too large");
		}
	}

	/** Like require, but accepts a missing value. */
	public void requireIfPresent(String field, BigDecimal value) {
		if (value != null) {
			require(field, value);
		}
	}

	private InvalidValueException invalid(String field, String problem) {
		return new InvalidValueException(field, "the value is " + problem + ", it must be " + description);
	}
}
