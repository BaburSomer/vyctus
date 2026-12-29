/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.api.exception;

/**
 * Thrown when a value of a DTO is missing or not allowed. The message explains which field is wrong, why, and what is
 * allowed. It does not contain the value itself, because values such as weight and height are personal data.
 */
public class InvalidValueException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String field;
	private final String reason;

	public InvalidValueException(String field, String reason) {
		super("Invalid " + field + ": " + reason);
		this.field  = field;
		this.reason = reason;
	}

	/** The wrong field, e.g. weight or mealItems[0].amount. */
	public String getField() {
		return field;
	}

	public String getReason() {
		return reason;
	}
}
