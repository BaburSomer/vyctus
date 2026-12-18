/**
 * @Autor: 	 Babür Somer
 * @Date:	 15.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.exception;

/**
 * Thrown when a locale id is unknown or inactive in the localization module.
 */
public class InvalidLocaleException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final String localeId;

	public InvalidLocaleException(String localeId) {
		super("Invalid locale: " + localeId);
		this.localeId = localeId;
	}

	public String getLocaleId() {
		return localeId;
	}
}
