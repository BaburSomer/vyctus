/**
 * @Autor: 	 Babür Somer
 * @Date:	 01.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service.impl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;


public class UserServiceImpl implements UserService {

	@Override
	public List<UserDTO> listUsers() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Optional<UserDTO> getUserByOid(UUID oid) {
		// TODO Auto-generated method stub
		return Optional.empty();
	}

	@Override
	public List<RoleDTO> listRolesForUser(UUID oid) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public UserDTO insert(UserDTO dto) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Optional<UserDTO> update(UUID oid, UserDTO dto) {
		// TODO Auto-generated method stub
		return Optional.empty();
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Optional<UserDTO> patchByOid(UUID oid, UserDTO dto) {
		// TODO Auto-generated method stub
		return Optional.empty();
	}

}