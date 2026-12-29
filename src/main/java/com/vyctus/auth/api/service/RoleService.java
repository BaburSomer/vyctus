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

public interface RoleService {

	List<RoleDTO> listRoles();

	Optional<RoleDTO> findRoleByOid(UUID oid);

	RoleDTO insert(RoleDTO dto);

	/** The DTO must carry the current version, otherwise a StaleVersionException is thrown. */
	Optional<RoleDTO> update(UUID oid, RoleDTO dto);

	/**
	 * Returns false for an unknown oid. Throws a RoleInUseException while a user has the role, or Spring's
	 * DataIntegrityViolationException when the role is assigned at the same moment.
	 */
	Boolean deleteByOid(UUID oid);

	/** The DTO must carry the current version, otherwise a StaleVersionException is thrown. */
	Optional<RoleDTO> patchByOid(UUID oid, RoleDTO dto);

	List<UserDTO> retrieveUsersForRole(UUID oid);

}