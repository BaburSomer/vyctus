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

	Optional<UserDTO> getUserByOid(UUID oid);

	List<RoleDTO> listRolesForUser(UUID oid);

	UserDTO insert(UserDTO user);

	Optional<UserDTO> update(UUID oid, UserDTO user);

	Boolean deleteById(UUID oid);

	Optional<UserDTO> patchById(UUID oid, UserDTO user);

}