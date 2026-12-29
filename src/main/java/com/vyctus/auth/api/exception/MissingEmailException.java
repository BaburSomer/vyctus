/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.exception;

/**
 * Thrown when a user has no e-mail address.
 */
public class MissingEmailException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	public MissingEmailException() {
		super("A user must have an e-mail address");
	}
}
