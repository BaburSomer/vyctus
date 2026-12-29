/**
 * @Autor: 	 Babür Somer
 * @Date:	 01.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service.impl;

import java.text.Normalizer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.hibernate.Hibernate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.event.UserDeletedEvent;
import com.vyctus.auth.api.exception.EmailAlreadyUsedException;
import com.vyctus.auth.api.exception.MissingEmailException;
import com.vyctus.auth.api.exception.UnknownRoleException;
import com.vyctus.auth.api.exception.UnknownUserException;
import com.vyctus.auth.api.exception.UsernameAlreadyUsedException;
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

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class UserServiceImpl implements UserService {

	private static final Pattern NO_LETTER_OR_DIGIT = Pattern.compile("[^\\p{L}\\p{M}\\p{N}]+");

	/** For names without any letter or digit. */
	private static final String FALLBACK_USERNAME = "User";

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
		user.setEmail(checkEmail(dto.getEmail(), null));
		user.setUsername(chooseUsername(dto.getUsername(), null, dto.getFirstName(), dto.getLastName(), null));

		User saved = this.repo.save(user);
		repo.flush(); // a constraint error must come before the log line
		log.info("User {} inserted", user.getOid());
		return this.mapper.toDto(saved);
	}

	@Override
	public Optional<UserDTO> update(UUID oid, UserDTO dto) {
		return repo.findById(oid).map(user -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), user.getVersion());
			String email = checkEmail(dto.getEmail(), oid);
			String username = chooseUsername(dto.getUsername(), user.getUsername(), dto.getFirstName(), dto.getLastName(),
					oid);

			user.setFirstName(dto.getFirstName());
			user.setMiddleName(dto.getMiddleName());
			user.setLastName(dto.getLastName());
			user.setUsername(username);
			user.setEmail(email);
			user.setBirthDate(dto.getBirthDate());
			user.setHeight(dto.getHeight());

			User updated = repo.save(user);
			repo.flush(); // raises the version before it is mapped
			log.info("User {} updated", oid);

			return mapper.toDto(updated);
		});
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
		if (!this.repo.existsById(oid)) {
			return false;
		}

		repo.findById(oid).ifPresent(user -> user.getUserRoles()
				.forEach(userRole -> removeFromLoadedRole(userRole.getRole(), userRole)));
		userRoleRepo.deleteByUserOid(oid);
		userPreferenceRepo.deleteByUserOid(oid);
		this.repo.deleteById(oid);
		eventPublisher.publishEvent(new UserDeletedEvent(oid));
		repo.flush(); // a constraint error must come before the log line
		log.info("User {} deleted", oid);
		return true;
	}

	@Override
	public Optional<UserDTO> patchByOid(UUID oid, UserDTO dto) {
		return repo.findById(oid).map(user -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), user.getVersion());

			// The checks query the database, so they come before the first change: a change would be flushed too early.
			String firstName = dto.getFirstName() != null ? dto.getFirstName() : user.getFirstName();
			String lastName = dto.getLastName() != null ? dto.getLastName() : user.getLastName();
			String email = dto.getEmail() != null ? checkEmail(dto.getEmail(), oid) : user.getEmail();
			String username = chooseUsername(dto.getUsername(), user.getUsername(), firstName, lastName, oid);

			user.setFirstName(firstName);
			user.setLastName(lastName);
			user.setEmail(email);
			user.setUsername(username);
			if (dto.getMiddleName() != null) {
				user.setMiddleName(dto.getMiddleName());
			}
			if (dto.getBirthDate() != null) {
				user.setBirthDate(dto.getBirthDate());
			}
			if (dto.getHeight() != null) {
				user.setHeight(dto.getHeight());
			}

			User updated = repo.save(user);
			repo.flush(); // raises the version before it is mapped
			log.info("User {} patched", oid);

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
		if (Hibernate.isInitialized(role.getUserRoles())) {
			role.getUserRoles().add(userRole);
		}
		userRoleRepo.flush(); // a constraint error must come before the log line
		log.info("Role {} assigned to user {}", roleOid, userOid);
		return true;
	}

	@Override
	public boolean removeRole(UUID userOid, UUID roleOid) {
		User user = requireUser(userOid);
		Role role = requireRole(roleOid);

		return userRoleRepo.findUserRole(userOid, roleOid).map(userRole -> {
			user.getUserRoles().remove(userRole);
			removeFromLoadedRole(role, userRole);
			userRoleRepo.delete(userRole);
			userRoleRepo.flush(); // a constraint error must come before the log line
			log.info("Role {} removed from user {}", roleOid, userOid);
			return true;
		}).orElse(false);
	}

	/** The normalized e-mail; it must not belong to a user other than the given one (null for a new user). */
	private String checkEmail(String email, UUID userOid) {
		if (isBlank(email)) {
			throw new MissingEmailException();
		}
		String normalized = normalize(email);
		if (belongsToOther(repo.retrieveOidForEmail(normalized), userOid)) {
			throw new EmailAlreadyUsedException();
		}
		return normalized;
	}

	/** The given user name, else the stored one, else a free one generated from first and last name. */
	private String chooseUsername(String given, String stored, String firstName, String lastName, UUID userOid) {
		if (!isBlank(given)) {
			String normalized = normalize(given);
			if (belongsToOther(repo.retrieveOidForUsername(normalized), userOid)) {
				throw new UsernameAlreadyUsedException();
			}
			return normalized;
		}
		if (stored != null) {
			return stored;
		}

		String base = normalize(toPascalCase(firstName) + toPascalCase(lastName));
		if (base.isEmpty()) {
			base = FALLBACK_USERNAME;
		}
		String candidate = base;
		for (int number = 2; repo.retrieveOidForUsername(candidate).isPresent(); number++) {
			candidate = base + number;
		}
		return candidate;
	}

	private static boolean belongsToOther(Optional<UUID> owner, UUID userOid) {
		return owner.filter(oid -> !oid.equals(userOid)).isPresent();
	}

	/** "ayşe nur" becomes "AyşeNur"; the other letters keep their case, so that "McDonald" stays as it is. */
	private static String toPascalCase(String name) {
		if (name == null) {
			return "";
		}
		return NO_LETTER_OR_DIGIT.splitAsStream(name).filter(word -> !word.isEmpty())
				.map(word -> Character.toString(Character.toTitleCase(word.codePointAt(0)))
						+ word.substring(word.offsetByCodePoints(0, 1)))
				.collect(Collectors.joining());
	}

	/** Trimmed and in composed form (NFC), so that two texts that look the same are the same. */
	private static String normalize(String text) {
		return Normalizer.normalize(text.strip(), Normalizer.Form.NFC);
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}

	/** Keeps the users of a role that is already loaded correct, without loading all users of any other role. */
	private static void removeFromLoadedRole(Role role, UserRole userRole) {
		if (Hibernate.isInitialized(role.getUserRoles())) {
			role.getUserRoles().remove(userRole);
		}
	}

	private User requireUser(UUID oid) {
		return Optional.ofNullable(oid).flatMap(repo::findById).orElseThrow(() -> new UnknownUserException(oid));
	}

	private Role requireRole(UUID oid) {
		return Optional.ofNullable(oid).flatMap(roleRepo::findById).orElseThrow(() -> new UnknownRoleException(oid));
	}
}
