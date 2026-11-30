/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service.impl;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.RoleService;
import com.vyctus.auth.internal.mapper.RoleMapper;
import com.vyctus.auth.internal.repository.RoleRepository;

public class RoleServiceImpl implements RoleService {

	private final RoleRepository repository;
	private final RoleMapper     mapper;

	public RoleServiceImpl(RoleRepository repository, RoleMapper mapper) {
		super();
		this.repository = repository;
		this.mapper = mapper;
	}

	@Override
	public List<RoleDTO> listRoles() {
		return this.repository.findAll().stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<RoleDTO> getRoleByOid(UUID oid) {
		// TODO Auto-generated method stub
		return Optional.empty();
	}

	@Override
	public RoleDTO insert(RoleDTO role) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Optional<RoleDTO> update(UUID oid, RoleDTO role) {
		// TODO Auto-generated method stub
		return Optional.empty();
	}

	@Override
	public Boolean deleteById(UUID oid) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Optional<RoleDTO> patchById(UUID oid, RoleDTO role) {
		// TODO Auto-generated method stub
		return Optional.empty();
	}

	@Override
	public List<UserDTO> listUsersForRole(UUID oid) {
		// TODO Auto-generated method stub
		return null;
	}

}