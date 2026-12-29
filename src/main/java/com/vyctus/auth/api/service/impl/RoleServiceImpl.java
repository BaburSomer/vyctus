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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.exception.RoleInUseException;
import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.RoleService;
import com.vyctus.auth.internal.entity.Role;
import com.vyctus.auth.internal.entity.UserRole;
import com.vyctus.auth.internal.mapper.RoleMapper;
import com.vyctus.auth.internal.mapper.UserMapper;
import com.vyctus.auth.internal.repository.RoleRepository;
import com.vyctus.auth.internal.repository.UserRoleRepository;
import com.vyctus.common.version.VersionCheck;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class RoleServiceImpl implements RoleService {

	private final RoleRepository     repo;
	private final RoleMapper         mapper;
	private final UserMapper         userMapper;
	private final UserRoleRepository userRoleRepo;

	public RoleServiceImpl(RoleRepository repository, RoleMapper mapper, UserMapper userMapper,
			UserRoleRepository userRoleRepo) {
		super();
		this.repo         = repository;
		this.mapper       = mapper;
		this.userMapper   = userMapper;
		this.userRoleRepo = userRoleRepo;
	}

	@Override
	public List<RoleDTO> listRoles() {
		return this.repo.findAll().stream().map(this.mapper::toDto).toList();
	}

	@Override
	public Optional<RoleDTO> findRoleByOid(UUID oid) {
		return this.repo.findById(oid).map(this.mapper::toDto);
	}

	@Override
	public RoleDTO insert(RoleDTO dto) {
		Role role = this.mapper.toEntity(dto);
		// An insert always creates a new row: the database identity of the DTO is ignored.
		role.setOid(null);
		role.setVersion(null);

		Role saved = this.repo.save(role);
		repo.flush(); // a constraint error must come before the log line
		log.info("Role {} inserted", saved.getOid());
		return this.mapper.toDto(saved);
	}

	@Override
	public Optional<RoleDTO> update(UUID oid, RoleDTO dto) {
		return repo.findById(oid).map(role -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), role.getVersion());
			role.setName(dto.getName());
			role.setDescription(dto.getDescription());

			Role updated = repo.save(role);
			repo.flush(); // raises the version before it is mapped
			log.info("Role {} updated", oid);

			return mapper.toDto(updated);
		});
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
		if (!repo.existsById(oid)) {
			return false;
		}
		if (userRoleRepo.existsByRoleOid(oid)) {
			throw new RoleInUseException(oid);
		}

		repo.deleteById(oid);
		repo.flush(); // a constraint error must come before the log line
		log.info("Role {} deleted", oid);
		return true;
	}

	@Override
	public Optional<RoleDTO> patchByOid(UUID oid, RoleDTO dto) {
		return repo.findById(oid).map(role -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), role.getVersion());

			if (dto.getName() != null) {
				role.setName(dto.getName());
			}

			if (dto.getDescription() != null) {
				role.setDescription(dto.getDescription());
			}

			Role updated = repo.save(role);
			repo.flush(); // raises the version before it is mapped
			log.info("Role {} patched", oid);

			return mapper.toDto(updated);
		});
	}

	@Override
	public List<UserDTO> retrieveUsersForRole(UUID oid) {
		Optional<Role> roleOptional = repo.findById(oid);

		if (roleOptional.isEmpty()) {
			return List.of();
		}

		Role role = roleOptional.get();

		return role.getUserRoles().stream().map(UserRole::getUser).map(user -> userMapper.toDto(user)).toList();
	}
}