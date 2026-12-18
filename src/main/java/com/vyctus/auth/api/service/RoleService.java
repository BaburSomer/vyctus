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

	Optional<RoleDTO> update(UUID oid, RoleDTO dto);

	Boolean deleteByOid(UUID oid);

	Optional<RoleDTO> patchByOid(UUID oid, RoleDTO dto);

	List<UserDTO> retrieveUsersForRole(UUID oid);

}