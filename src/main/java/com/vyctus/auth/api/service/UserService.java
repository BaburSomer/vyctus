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

public interface UserService {

	List<UserDTO> listUsers();

	Optional<UserDTO> findUserByOid(UUID oid);

	List<RoleDTO> retrieveRolesForUser(UUID oid);

	UserDTO insert(UserDTO dto);

	/** The DTO must carry the current version, otherwise a StaleVersionException is thrown. */
	Optional<UserDTO> update(UUID oid, UserDTO dto);

	Boolean deleteByOid(UUID oid);

	/** The DTO must carry the current version, otherwise a StaleVersionException is thrown. */
	Optional<UserDTO> patchByOid(UUID oid, UserDTO dto);

}