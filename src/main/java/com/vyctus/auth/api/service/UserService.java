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
 * <p>
 * E-mail and user name are unique without regard to case. insert and update require an e-mail (MissingEmailException).
 * A user without a user name gets one from first and last name in PascalCase, with a number when it is taken
 * (AdaLovelace2). A given value of another user is rejected with an EmailAlreadyUsedException or a
 * UsernameAlreadyUsedException. patchByOid ignores a blank user name, but rejects a blank e-mail.
 * <p>
 * The database has the last word on simultaneous calls: when another transaction takes the same e-mail or user name (also
 * a generated one), assigns the same role or deletes the role at the same moment, the second one fails with Spring's
 * DataIntegrityViolationException and can be repeated.
 */
public interface UserService {

	List<UserDTO> listUsers();

	Optional<UserDTO> findUserByOid(UUID oid);

	List<RoleDTO> retrieveRolesForUser(UUID oid);

	UserDTO insert(UserDTO dto);

	/**
	 * The DTO must carry the current version, otherwise a StaleVersionException is thrown. Without a user name in the DTO
	 * the stored one is kept.
	 */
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
