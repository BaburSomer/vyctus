/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.exception;

/**
 * Thrown when the given user name belongs to another user.
 */
public class UsernameAlreadyUsedException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	public UsernameAlreadyUsedException(String username) {
		super("The user name is already used by another user: " + username);
	}
}
