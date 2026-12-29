/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.exception;

import java.util.UUID;

/**
 * Thrown when a role oid is unknown.
 */
public class UnknownRoleException extends IllegalArgumentException {

	private static final long serialVersionUID = 1L;

	private final UUID roleOid;

	public UnknownRoleException(UUID roleOid) {
		super("Unknown role: " + roleOid);
		this.roleOid = roleOid;
	}

	public UUID getRoleOid() {
		return roleOid;
	}
}
