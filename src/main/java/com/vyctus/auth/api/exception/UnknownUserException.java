/**
 * @Autor: 	 Babür Somer
 * @Date:	 28.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.exception;

import java.util.UUID;

/**
 * Thrown when a user oid is unknown.
 */
public class UnknownUserException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final UUID userOid;

	public UnknownUserException(UUID userOid) {
		super("Unknown user: " + userOid);
		this.userOid = userOid;
	}

	public UUID getUserOid() {
		return userOid;
	}
}
