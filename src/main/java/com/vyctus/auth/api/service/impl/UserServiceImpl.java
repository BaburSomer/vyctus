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

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.event.UserDeletedEvent;
import com.vyctus.auth.api.exception.UnknownRoleException;
import com.vyctus.auth.api.exception.UnknownUserException;
import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.auth.internal.entity.Role;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.entity.UserRole;
import com.vyctus.auth.internal.mapper.RoleMapper;
import com.vyctus.auth.internal.mapper.UserMapper;
import com.vyctus.auth.internal.repository.RoleRepository;
import com.vyctus.auth.internal.repository.UserPreferenceRepository;
import com.vyctus.auth.internal.repository.UserRepository;
import com.vyctus.auth.internal.repository.UserRoleRepository;
import com.vyctus.common.version.VersionCheck;

@Service
@Transactional
public class UserServiceImpl implements UserService {

	private final UserRepository            repo;
	private final UserMapper                mapper;
	private final RoleMapper                roleMapper;
	private final RoleRepository            roleRepo;
	private final UserRoleRepository        userRoleRepo;
	private final UserPreferenceRepository  userPreferenceRepo;
	private final ApplicationEventPublisher eventPublisher;

	public UserServiceImpl(UserRepository repo, UserMapper mapper, RoleMapper roleMapper, RoleRepository roleRepo,
			UserRoleRepository userRoleRepo, UserPreferenceRepository userPreferenceRepo,
			ApplicationEventPublisher eventPublisher) {
		super();
		this.repo               = repo;
		this.mapper             = mapper;
		this.roleMapper         = roleMapper;
		this.roleRepo           = roleRepo;
		this.userRoleRepo       = userRoleRepo;
		this.userPreferenceRepo = userPreferenceRepo;
		this.eventPublisher     = eventPublisher;
	}

	@Override
	public List<UserDTO> listUsers() {
		return repo.findAll().stream().map(this.mapper::toDto).toList();
	}

	@Override
	public Optional<UserDTO> findUserByOid(UUID oid) {

		return this.repo.findById(oid).map(this.mapper::toDto);
	}

	@Override
	public List<RoleDTO> retrieveRolesForUser(UUID oid) {
		Optional<User> userOptional = repo.findById(oid);

		if (userOptional.isEmpty()) {
			return List.of();
		}

		User user = userOptional.get();

		return user.getUserRoles().stream().map(UserRole::getRole).map(role -> roleMapper.toDto(role)).toList();
	}

	@Override
	public UserDTO insert(UserDTO dto) {
		User user = this.mapper.toEntity(dto);
		// An insert always creates a new row: the database identity of the DTO is ignored.
		user.setOid(null);
		user.setVersion(null);

		return this.mapper.toDto(this.repo.save(user));
	}

	@Override
	public Optional<UserDTO> update(UUID oid, UserDTO dto) {
		return repo.findById(oid).map(user -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), user.getVersion());
			user.setFirstName(dto.getFirstName());
			user.setLastName(dto.getLastName());
			user.setBirthDate(dto.getBirthDate());
			user.setHeight(dto.getHeight());

			User updated = repo.save(user);
			repo.flush(); // raises the version before it is mapped

			return mapper.toDto(updated);
		});
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
		if (!this.repo.existsById(oid)) {
			return false;
		}

		userRoleRepo.deleteByUserOid(oid);
		userPreferenceRepo.deleteByUserOid(oid);
		this.repo.deleteById(oid);
		eventPublisher.publishEvent(new UserDeletedEvent(oid));
		return true;
	}

	@Override
	public Optional<UserDTO> patchByOid(UUID oid, UserDTO dto) {
		return repo.findById(oid).map(user -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), user.getVersion());

			if (dto.getFirstName() != null) {
				user.setFirstName(dto.getFirstName());
			}
			if (dto.getLastName() != null) {
				user.setLastName(dto.getLastName());
			}
			if (dto.getBirthDate() != null) {
				user.setBirthDate(dto.getBirthDate());
			}
			if (dto.getHeight() != null) {
				user.setHeight(dto.getHeight());
			}

			User updated = repo.save(user);
			repo.flush(); // raises the version before it is mapped

			return mapper.toDto(updated);
		});
	}

	@Override
	public boolean assignRole(UUID userOid, UUID roleOid) {
		User user = requireUser(userOid);
		Role role = requireRole(roleOid);

		if (userRoleRepo.findUserRole(userOid, roleOid).isPresent()) {
			return false;
		}

		UserRole userRole = new UserRole();
		userRole.setUser(user);
		userRole.setRole(role);
		userRoleRepo.save(userRole);
		user.getUserRoles().add(userRole);
		return true;
	}

	@Override
	public boolean removeRole(UUID userOid, UUID roleOid) {
		User user = requireUser(userOid);
		requireRole(roleOid);

		return userRoleRepo.findUserRole(userOid, roleOid).map(userRole -> {
			user.getUserRoles().remove(userRole);
			userRoleRepo.delete(userRole);
			return true;
		}).orElse(false);
	}

	private User requireUser(UUID oid) {
		return Optional.ofNullable(oid).flatMap(repo::findById).orElseThrow(() -> new UnknownUserException(oid));
	}

	private Role requireRole(UUID oid) {
		return Optional.ofNullable(oid).flatMap(roleRepo::findById).orElseThrow(() -> new UnknownRoleException(oid));
	}
}
