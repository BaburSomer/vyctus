/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.exception;

import java.util.UUID;

/**
 * Thrown when a role cannot be deleted because a user has it.
 */
public class RoleInUseException extends IllegalStateException {

	private static final long serialVersionUID = 1L;

	private final UUID roleOid;

	public RoleInUseException(UUID roleOid) {
		super("Role is assigned to a user: " + roleOid);
		this.roleOid = roleOid;
	}

	public UUID getRoleOid() {
		return roleOid;
	}
}
