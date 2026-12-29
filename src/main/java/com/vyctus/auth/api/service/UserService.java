/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;

/**
 * The roles of a UserDTO are read-only: insert, update and patchByOid ignore them. Use assignRole and removeRole.
 */
public interface UserService {

	List<UserDTO> listUsers();

	Optional<UserDTO> findUserByOid(UUID oid);

	List<RoleDTO> retrieveRolesForUser(UUID oid);

	UserDTO insert(UserDTO dto);

	/** The DTO must carry the current version, otherwise a StaleVersionException is thrown. */
	Optional<UserDTO> update(UUID oid, UserDTO dto);

	/**
	 * Deletes the user with role assignments and preferences and publishes a UserDeletedEvent, so that the other modules
	 * delete their data of the user in the same transaction. Returns false for an unknown oid.
	 */
	Boolean deleteByOid(UUID oid);

	/** The DTO must carry the current version, otherwise a StaleVersionException is thrown. */
	Optional<UserDTO> patchByOid(UUID oid, UserDTO dto);

	/**
	 * Returns false when the user already has the role. Throws an UnknownUserException or an UnknownRoleException. The
	 * version of the user is not raised.
	 */
	boolean assignRole(UUID userOid, UUID roleOid);

	/** Returns false when the user does not have the role; otherwise like assignRole. */
	boolean removeRole(UUID userOid, UUID roleOid);

}
