/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.exception;

/**
 * Thrown when the e-mail address belongs to another user. The message leaves the address out: it is personal data.
 */
public class EmailAlreadyUsedException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	public EmailAlreadyUsedException() {
		super("The e-mail address is already used by another user");
	}
}
