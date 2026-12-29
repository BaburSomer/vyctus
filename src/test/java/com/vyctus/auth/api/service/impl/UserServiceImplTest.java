/**
 * @Autor: 	 Babür Somer
 * @Date:	 01.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service.impl;

import static org.mockito.Mockito.doThrow;
import static com.vyctus.common.logging.LogAssertions.assertOnlyLogged;
import static com.vyctus.common.logging.LogAssertions.assertNothingLogged;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.auth.api.event.UserDeletedEvent;
import com.vyctus.auth.api.exception.EmailAlreadyUsedException;
import com.vyctus.auth.api.exception.MissingEmailException;
import com.vyctus.auth.api.exception.UnknownRoleException;
import com.vyctus.auth.api.exception.UnknownUserException;
import com.vyctus.auth.api.exception.UsernameAlreadyUsedException;
import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.internal.entity.Role;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.entity.UserRole;
import com.vyctus.auth.internal.mapper.RoleMapper;
import com.vyctus.auth.internal.mapper.UserMapper;
import com.vyctus.auth.internal.repository.RoleRepository;
import com.vyctus.auth.internal.repository.UserPreferenceRepository;
import com.vyctus.auth.internal.repository.UserRepository;
import com.vyctus.auth.internal.repository.UserRoleRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

	@Mock
	private UserRepository repo;

	@Mock
	private UserMapper mapper;

	@Mock
	private RoleMapper roleMapper;

	@Mock
	private RoleRepository roleRepo;

	@Mock
	private UserRoleRepository userRoleRepo;

	@Mock
	private UserPreferenceRepository userPreferenceRepo;

	@Mock
	private ApplicationEventPublisher eventPublisher;

	@InjectMocks
	private UserServiceImpl service;

	private User entity1;
	private User entity2;

	private UserDTO dto1;
	private UserDTO dto2;

	@BeforeEach
	void setUp() throws Exception {
		this.entity1 = User.builder().firstName("Max").lastName("Sample").birthDate(Date.valueOf(LocalDate.of(1980, 1, 15)))
				.height(new BigDecimal("169.3")).createdBy("The Tester").oid(UUID.randomUUID()).version(3).build();
		this.entity2 = User.builder().firstName("Mia").lastName("Sample").birthDate(Date.valueOf(LocalDate.of(1985, 3, 2))).height(new BigDecimal("163.3"))
				.createdBy("The Tester").oid(UUID.randomUUID()).build();

		this.dto1 = new UserDTO();
		this.dto1.setOid(entity1.getOid());
		this.dto1.setFirstName(entity1.getFirstName());
		this.dto1.setLastName(entity1.getLastName());
		this.dto1.setEmail("max@example.com");
		
		this.dto2 = new UserDTO();
		this.dto2.setOid(entity2.getOid());
		this.dto2.setFirstName(entity2.getFirstName());
		this.dto2.setLastName(entity2.getLastName());
	}

	@Test
	void shouldListAllUsers() {
		when(repo.findAll()).thenReturn(List.of(entity1, entity2));
		when(mapper.toDto(entity1)).thenReturn(dto1);
		when(mapper.toDto(entity2)).thenReturn(dto2);

		List<UserDTO> result = service.listUsers();

		assertThat(result).hasSize(2);
		assertThat(result).extracting(UserDTO::getFirstName).containsExactly("Max", "Mia");

		verify(repo).findAll();
	}

	@Test
	void shouldFindUserByOid() {
		UUID uuid = entity1.getOid();

		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(mapper.toDto(entity1)).thenReturn(dto1);

		Optional<UserDTO> result = service.findUserByOid(uuid);

		assertThat(result).isPresent();
		assertThat(result.get().getFirstName()).isEqualTo("Max");
	}

	@Test
	void shouldReturnEmptyWhenUserDoesNotExist() {
		UUID uuid = UUID.randomUUID();

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<UserDTO> result = service.findUserByOid(uuid);

		assertThat(result).isEmpty();
		verify(repo).findById(uuid);
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldInsertUser() {

		User savedEntity = User.builder().oid(entity1.getOid()).firstName(entity1.getFirstName()).lastName(entity1.getLastName()).build();

		UserDTO expected = new UserDTO();
		expected.setOid(dto1.getOid());
		expected.setFirstName(dto1.getFirstName());
		expected.setLastName(dto1.getLastName());

		when(mapper.toEntity(dto1)).thenReturn(entity1);
		when(repo.save(entity1)).thenReturn(savedEntity);
		when(mapper.toDto(savedEntity)).thenReturn(expected);

		UserDTO result = service.insert(dto1);

		assertThat(result).isNotNull();
		assertThat(result.getOid()).isEqualTo(expected.getOid());
		assertThat(result.getFirstName()).isEqualTo(expected.getFirstName());
		assertThat(result.getLastName()).isEqualTo(expected.getLastName());

		verify(mapper).toEntity(dto1);
		verify(repo).save(entity1);
		verify(mapper).toDto(savedEntity);
	}

	@Test
	void shouldUpdateUser() {

		UUID uuid = entity1.getOid();

		UserDTO input = new UserDTO();
		input.setVersion(entity1.getVersion());
		input.setFirstName("Tester");
		input.setLastName("The Tester");
		input.setEmail("tester@example.com");

		UserDTO expected = new UserDTO();
		expected.setOid(uuid);
		expected.setFirstName(input.getFirstName());
		expected.setLastName(input.getLastName());

		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(expected);

		Optional<UserDTO> result = service.update(uuid, input);

		assertThat(result).isPresent();
		assertThat(result.get().getFirstName()).isEqualTo("Tester");
		assertThat(result.get().getLastName()).isEqualTo("The Tester");

		verify(repo).findById(uuid);
		verify(repo).save(entity1);
		verify(mapper).toDto(entity1);
	}

	@Test
	void shouldReturnEmptyWhenUpdatingNonExistingUser() {

		UUID uuid = UUID.randomUUID();

		UserDTO input = new UserDTO();
		input.setFirstName("Tester");

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<UserDTO> result = service.update(uuid, input);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verify(repo, never()).save(any());
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldPatchUser() {

		UUID uuid = entity1.getOid();

		entity1.setFirstName("Tester");
		entity1.setLastName("The Tester");

		UserDTO input = new UserDTO();
		input.setVersion(entity1.getVersion());
		input.setFirstName("Another Tester");
		// LastName intentionally omitted.

		UserDTO expected = new UserDTO();
		expected.setOid(uuid);
		expected.setFirstName("Another Tester");
		expected.setLastName("The Tester");

		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(expected);

		Optional<UserDTO> result = service.patchByOid(uuid, input);

		assertThat(result).isPresent();
		assertThat(result.get().getFirstName()).isEqualTo("Another Tester");
		assertThat(result.get().getLastName()).isEqualTo("The Tester");

		verify(repo).findById(uuid);
		verify(repo).save(entity1);
		verify(mapper).toDto(entity1);
	}

	@Test
	void shouldReturnEmptyWhenPatchingNonExistingUser() {

		UUID uuid = UUID.randomUUID();

		UserDTO input = new UserDTO();
		input.setFirstName("The Tester");

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<UserDTO> result = service.patchByOid(uuid, input);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verify(repo, never()).save(any());
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldDeleteUser() {

		UUID uuid = entity1.getOid();

		when(repo.existsById(uuid)).thenReturn(true);

		Boolean result = service.deleteByOid(uuid);

		assertThat(result).isTrue();

		verify(repo).existsById(uuid);
		verify(repo).deleteById(uuid);
	}

	@Test
	void shouldReturnFalseWhenDeletingNonExistingUser() {

		UUID uuid = UUID.randomUUID();

		when(repo.existsById(uuid)).thenReturn(false);

		Boolean result = service.deleteByOid(uuid);

		assertThat(result).isFalse();

		verify(repo).existsById(uuid);
		verify(repo, never()).deleteById(any());
	}

	@Test
	void shouldRetrieveRolesForUser() {
		UUID userOid = entity1.getOid();

		Role r1 = Role.builder().name("Role 1").description("The role number 1").oid(UUID.randomUUID()).build();
		Role r2 = Role.builder().name("Role 2").description("The role number 2").oid(UUID.randomUUID()).build();
		
		UserRole assignment1 = new UserRole();
		assignment1.setUser(entity1);
		assignment1.setRole(r1);
		
		UserRole assignment2 = new UserRole();
		assignment2.setUser(entity1);
		assignment2.setRole(r2);

		entity1.getUserRoles().add(assignment1);
		entity1.getUserRoles().add(assignment2);

		RoleDTO dto1 = new RoleDTO();
		dto1.setOid(r1.getOid());

		RoleDTO dto2 = new RoleDTO();
		dto2.setOid(r2.getOid());

		when(repo.findById(userOid)).thenReturn(Optional.of(entity1));
		when(roleMapper.toDto(r1)).thenReturn(dto1);
		when(roleMapper.toDto(r2)).thenReturn(dto2);

		List<RoleDTO> result = service.retrieveRolesForUser(userOid);

		assertThat(result).hasSize(2);
		assertThat(result).extracting(RoleDTO::getOid).containsExactlyInAnyOrder(r1.getOid(), r2.getOid());

		verify(repo).findById(userOid);
		verify(roleMapper).toDto(r1);
		verify(roleMapper).toDto(r2);
	}

	@Test
	void shouldReturnEmptyListWhenUserHasNoRoles() {

		UUID uuid = entity1.getOid();

		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));

		List<RoleDTO> result = service.retrieveRolesForUser(uuid);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verifyNoInteractions(roleMapper);
	}

	@Test
	void shouldReturnEmptyListWhenUserDoesNotExist() {

		UUID uuid = UUID.randomUUID();

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		List<RoleDTO> result = service.retrieveRolesForUser(uuid);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verifyNoInteractions(roleMapper);
	}

	@Test
	void shouldPatchAllGivenFieldsOfUser() {
		UUID uuid = entity1.getOid();
		UserDTO input = new UserDTO();
		input.setVersion(entity1.getVersion());
		input.setFirstName("Ada");
		input.setLastName("Lovelace");
		input.setBirthDate(java.sql.Date.valueOf("1815-12-10"));
		input.setHeight(new java.math.BigDecimal("165.0"));
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(new UserDTO());

		assertThat(service.patchByOid(uuid, input)).isPresent();

		assertThat(entity1.getFirstName()).isEqualTo("Ada");
		assertThat(entity1.getLastName()).isEqualTo("Lovelace");
		assertThat(entity1.getBirthDate()).isEqualTo(java.sql.Date.valueOf("1815-12-10"));
		assertThat(entity1.getHeight()).isEqualByComparingTo("165.0");
	}

	@Test
	void shouldKeepAllFieldsWhenPatchingUserWithEmptyInput() {
		UUID uuid = entity1.getOid();
		UserDTO input = new UserDTO();
		input.setVersion(entity1.getVersion());
		entity1.setFirstName("Tester");
		entity1.setLastName("The Tester");
		entity1.setBirthDate(java.sql.Date.valueOf("1990-01-01"));
		entity1.setHeight(new java.math.BigDecimal("180.0"));
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(new UserDTO());

		assertThat(service.patchByOid(uuid, input)).isPresent();

		assertThat(entity1.getFirstName()).isEqualTo("Tester");
		assertThat(entity1.getLastName()).isEqualTo("The Tester");
		assertThat(entity1.getBirthDate()).isEqualTo(java.sql.Date.valueOf("1990-01-01"));
		assertThat(entity1.getHeight()).isEqualByComparingTo("180.0");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectUpdateWhenVersionIsMissingOrNotCurrent(Integer version) {
		UUID uuid = entity1.getOid();
		String before = entity1.getFirstName();
		UserDTO input = new UserDTO();
		input.setFirstName("Outdated");
		input.setVersion(version);
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));

		assertThatThrownBy(() -> service.update(uuid, input)).isInstanceOf(StaleVersionException.class);

		assertThat(entity1.getFirstName()).isEqualTo(before);
		verify(repo, never()).save(any());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectPatchWhenVersionIsMissingOrNotCurrent(Integer version) {
		UUID uuid = entity1.getOid();
		String before = entity1.getFirstName();
		UserDTO input = new UserDTO();
		input.setFirstName("Outdated");
		input.setVersion(version);
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));

		assertThatThrownBy(() -> service.patchByOid(uuid, input)).isInstanceOf(StaleVersionException.class);

		assertThat(entity1.getFirstName()).isEqualTo(before);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldAssignRole() {
		Role role = newRole();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.empty());

		assertThat(service.assignRole(entity1.getOid(), role.getOid())).isTrue();

		ArgumentCaptor<UserRole> saved = ArgumentCaptor.forClass(UserRole.class);
		verify(userRoleRepo).save(saved.capture());
		assertThat(saved.getValue().getUser()).isSameAs(entity1);
		assertThat(saved.getValue().getRole()).isSameAs(role);
	}

	@Test
	void shouldReturnFalseWhenUserAlreadyHasRole() {
		Role role = newRole();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.of(new UserRole()));

		assertThat(service.assignRole(entity1.getOid(), role.getOid())).isFalse();

		verify(userRoleRepo, never()).save(any());
	}

	@Test
	void shouldRemoveRole() {
		Role role = newRole();
		UserRole userRole = new UserRole();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.of(userRole));

		assertThat(service.removeRole(entity1.getOid(), role.getOid())).isTrue();

		verify(userRoleRepo).delete(userRole);
	}

	@Test
	void shouldReturnFalseWhenUserDoesNotHaveRole() {
		Role role = newRole();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.empty());

		assertThat(service.removeRole(entity1.getOid(), role.getOid())).isFalse();

		verify(userRoleRepo, never()).delete(any());
	}

	@Test
	void shouldThrowUnknownUserExceptionWhenChangingRolesOfUnknownUser() {
		UUID unknown = UUID.randomUUID();
		UUID roleOid = UUID.randomUUID();
		when(repo.findById(unknown)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.assignRole(unknown, roleOid)).isInstanceOf(UnknownUserException.class)
				.hasMessageContaining(unknown.toString());
		assertThatThrownBy(() -> service.removeRole(unknown, roleOid)).isInstanceOf(UnknownUserException.class);
		verifyNoInteractions(userRoleRepo);
	}

	@Test
	void shouldThrowUnknownRoleExceptionWhenChangingUnknownRole() {
		UUID unknown = UUID.randomUUID();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(unknown)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.assignRole(entity1.getOid(), unknown)).isInstanceOf(UnknownRoleException.class)
				.hasMessageContaining(unknown.toString());
		assertThatThrownBy(() -> service.removeRole(entity1.getOid(), unknown)).isInstanceOf(UnknownRoleException.class);
		verifyNoInteractions(userRoleRepo);
	}

	@Test
	void shouldRejectChangingRolesWithoutOids() {
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));

		assertThatThrownBy(() -> service.assignRole(null, UUID.randomUUID())).isInstanceOf(UnknownUserException.class);
		assertThatThrownBy(() -> service.assignRole(entity1.getOid(), null)).isInstanceOf(UnknownRoleException.class);
	}

	@Test
	void shouldDeleteRolesAndPreferencesAndPublishEventWhenDeletingUser() {
		UUID uuid = entity1.getOid();
		when(repo.existsById(uuid)).thenReturn(true);

		assertThat(service.deleteByOid(uuid)).isTrue();

		verify(userRoleRepo).deleteByUserOid(uuid);
		verify(userPreferenceRepo).deleteByUserOid(uuid);
		verify(eventPublisher).publishEvent(new UserDeletedEvent(uuid));
	}

	@Test
	void shouldNotPublishEventWhenDeletingUnknownUser() {
		UUID unknown = UUID.randomUUID();
		when(repo.existsById(unknown)).thenReturn(false);

		assertThat(service.deleteByOid(unknown)).isFalse();

		verifyNoInteractions(eventPublisher, userRoleRepo, userPreferenceRepo);
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = "  ")
	void shouldRejectInsertAndUpdateWithoutEmail(String email) {
		dto1.setEmail(email);
		dto1.setVersion(entity1.getVersion());
		when(mapper.toEntity(dto1)).thenReturn(entity1);
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));

		assertThatThrownBy(() -> service.update(entity1.getOid(), dto1)).isInstanceOf(MissingEmailException.class);
		assertThatThrownBy(() -> service.insert(dto1)).isInstanceOf(MissingEmailException.class);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldRejectEmailOfAnotherUser() {
		dto1.setVersion(entity1.getVersion());
		UUID uuid = entity1.getOid();
		when(mapper.toEntity(dto1)).thenReturn(User.builder().build());
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.retrieveOidForEmail("max@example.com")).thenReturn(Optional.of(entity2.getOid()));

		assertThatThrownBy(() -> service.insert(dto1)).isInstanceOf(EmailAlreadyUsedException.class);
		assertThatThrownBy(() -> service.update(uuid, dto1)).isInstanceOf(EmailAlreadyUsedException.class);
		assertThatThrownBy(() -> service.patchByOid(uuid, dto1)).isInstanceOf(EmailAlreadyUsedException.class);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldRejectUsernameOfAnotherUser() {
		dto1.setVersion(entity1.getVersion());
		dto1.setUsername("Taken");
		UUID uuid = entity1.getOid();
		when(mapper.toEntity(dto1)).thenReturn(User.builder().build());
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.retrieveOidForUsername("Taken")).thenReturn(Optional.of(entity2.getOid()));

		assertThatThrownBy(() -> service.insert(dto1)).isInstanceOf(UsernameAlreadyUsedException.class)
				.hasMessageNotContaining("Taken");
		assertThatThrownBy(() -> service.update(uuid, dto1)).isInstanceOf(UsernameAlreadyUsedException.class);
		assertThatThrownBy(() -> service.patchByOid(uuid, dto1)).isInstanceOf(UsernameAlreadyUsedException.class);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldKeepOwnUsernameAndEmailInUpdate() {
		dto1.setVersion(entity1.getVersion());
		dto1.setUsername("MaxSample");
		UUID uuid = entity1.getOid();
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.retrieveOidForEmail("max@example.com")).thenReturn(Optional.of(uuid));
		when(repo.retrieveOidForUsername("MaxSample")).thenReturn(Optional.of(uuid));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		assertThat(service.update(uuid, dto1)).isPresent();

		assertThat(entity1.getUsername()).isEqualTo("MaxSample");
		assertThat(entity1.getEmail()).isEqualTo("max@example.com");
	}

	@ParameterizedTest
	@CsvSource({ "Ada, Lovelace, AdaLovelace", "ada, lovelace, AdaLovelace", "ayşe nur, yılmaz-öz, AyşeNurYılmazÖz",
			"Sinéad, O'Connor, SinéadOConnor", "Ada, McDonald, AdaMcDonald", "-, -, User" })
	void shouldGenerateUsernameInPascalCase(String firstName, String lastName, String expected) {
		dto1.setFirstName(firstName);
		dto1.setLastName(lastName);
		dto1.setMiddleName("Ignored");
		when(mapper.toEntity(dto1)).thenReturn(entity1);

		service.insert(dto1);

		assertThat(entity1.getUsername()).isEqualTo(expected);
	}

	@Test
	void shouldAppendNextFreeNumberToGeneratedUsername() {
		when(mapper.toEntity(dto1)).thenReturn(entity1);
		when(repo.retrieveOidForUsername("MaxSample")).thenReturn(Optional.of(UUID.randomUUID()));
		when(repo.retrieveOidForUsername("MaxSample2")).thenReturn(Optional.of(UUID.randomUUID()));
		when(repo.retrieveOidForUsername("MaxSample3")).thenReturn(Optional.empty());

		service.insert(dto1);

		assertThat(entity1.getUsername()).isEqualTo("MaxSample3");
	}

	@Test
	void shouldTrimGivenUsernameAndEmail() {
		dto1.setUsername(" ada ");
		dto1.setEmail(" ada@example.com ");
		when(mapper.toEntity(dto1)).thenReturn(entity1);

		service.insert(dto1);

		assertThat(entity1.getUsername()).isEqualTo("ada");
		assertThat(entity1.getEmail()).isEqualTo("ada@example.com");
	}

	@Test
	void shouldStoreUsernameAndEmailInComposedForm() {
		dto1.setUsername("Ays\u0327e");
		dto1.setEmail("ays\u0327e@example.com");
		when(mapper.toEntity(dto1)).thenReturn(entity1);

		service.insert(dto1);

		assertThat(entity1.getUsername()).isEqualTo("Ay\u015Fe");
		assertThat(entity1.getEmail()).isEqualTo("ay\u015Fe@example.com");
	}

	@Test
	void shouldGenerateUsernameInComposedForm() {
		dto1.setFirstName("Ays\u0327e");
		when(mapper.toEntity(dto1)).thenReturn(entity1);

		service.insert(dto1);

		assertThat(entity1.getUsername()).isEqualTo("Ay\u015FeSample");
	}

	@Test
	void shouldRejectBlankEmailInPatch() {
		UserDTO input = new UserDTO();
		input.setVersion(entity1.getVersion());
		input.setEmail(" ");
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));

		assertThatThrownBy(() -> service.patchByOid(entity1.getOid(), input)).isInstanceOf(MissingEmailException.class);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldKeepStoredUsernameWhenUpdateHasNone() {
		entity1.setUsername("Stored");
		entity1.setMiddleName("Old");
		dto1.setVersion(entity1.getVersion());
		dto1.setFirstName("Ada");
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		service.update(entity1.getOid(), dto1);

		assertThat(entity1.getUsername()).isEqualTo("Stored");
		assertThat(entity1.getMiddleName()).isNull();
	}

	@Test
	void shouldGenerateMissingUsernameInPatchAndLeaveMissingEmailAlone() {
		UserDTO input = new UserDTO();
		input.setVersion(entity1.getVersion());
		input.setFirstName("Ada");
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		service.patchByOid(entity1.getOid(), input);

		assertThat(entity1.getUsername()).isEqualTo("AdaSample");
		assertThat(entity1.getEmail()).isNull();
	}

	@Test
	void shouldPatchMiddleNameUsernameAndEmail() {
		entity1.setUsername("Stored");
		UserDTO input = new UserDTO();
		input.setVersion(entity1.getVersion());
		input.setMiddleName("Augusta");
		input.setUsername("ada");
		input.setEmail("ada@example.com");
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		service.patchByOid(entity1.getOid(), input);

		assertThat(entity1.getMiddleName()).isEqualTo("Augusta");
		assertThat(entity1.getUsername()).isEqualTo("ada");
		assertThat(entity1.getEmail()).isEqualTo("ada@example.com");
	}

	private static Role newRole() {
		return Role.builder().oid(UUID.randomUUID()).name("AUDITOR").createdBy("The Tester").build();
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogInsertedUser(CapturedOutput output) {
		UUID oid = UUID.randomUUID();
		when(mapper.toEntity(dto1)).thenReturn(entity1);
		// Like JPA: a new entity gets its oid when it is saved.
		when(repo.save(entity1)).thenAnswer(invocation -> {
			entity1.setOid(oid);
			return entity1;
		});

		service.insert(dto1);

		assertOnlyLogged(output, UserServiceImpl.class, LogLevel.INFO, "User " + oid + " inserted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogUpdatedUser(CapturedOutput output) {
		dto1.setVersion(entity1.getVersion());
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		service.update(entity1.getOid(), dto1);

		assertOnlyLogged(output, UserServiceImpl.class, LogLevel.INFO, "User " + entity1.getOid() + " updated");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogPatchedUser(CapturedOutput output) {
		dto1.setVersion(entity1.getVersion());
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		service.patchByOid(entity1.getOid(), dto1);

		assertOnlyLogged(output, UserServiceImpl.class, LogLevel.INFO, "User " + entity1.getOid() + " patched");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogDeletedUser(CapturedOutput output) {
		when(repo.existsById(entity1.getOid())).thenReturn(true);

		service.deleteByOid(entity1.getOid());

		assertOnlyLogged(output, UserServiceImpl.class, LogLevel.INFO, "User " + entity1.getOid() + " deleted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogAssignedRole(CapturedOutput output) {
		Role role = Role.builder().oid(UUID.randomUUID()).build();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.empty());

		service.assignRole(entity1.getOid(), role.getOid());

		assertOnlyLogged(output, UserServiceImpl.class, LogLevel.INFO, "Role " + role.getOid() + " assigned to user " + entity1.getOid());
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogRemovedRole(CapturedOutput output) {
		Role role = Role.builder().oid(UUID.randomUUID()).build();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.of(new UserRole()));

		service.removeRole(entity1.getOid(), role.getOid());

		assertOnlyLogged(output, UserServiceImpl.class, LogLevel.INFO, "Role " + role.getOid() + " removed from user " + entity1.getOid());
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogWhenNoUserIsChanged(CapturedOutput output) {
		UUID unknown = UUID.randomUUID();
		Role role = Role.builder().oid(UUID.randomUUID()).build();
		when(repo.findById(unknown)).thenReturn(Optional.empty());
		when(repo.existsById(unknown)).thenReturn(false);
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.of(new UserRole()),
				Optional.empty());

		service.update(unknown, dto1);
		service.patchByOid(unknown, dto1);
		service.deleteByOid(unknown);
		service.assignRole(entity1.getOid(), role.getOid()); // already assigned
		service.removeRole(entity1.getOid(), role.getOid()); // not assigned any more
		assertThatThrownBy(() -> service.update(entity1.getOid(), dto1)).isInstanceOf(StaleVersionException.class);

		assertNothingLogged(output, UserServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogInsertAndDeleteOfUserWhenFlushFails(CapturedOutput output) {
		when(mapper.toEntity(dto1)).thenReturn(entity1);
		when(repo.save(entity1)).thenReturn(entity1);
		when(repo.existsById(any())).thenReturn(true);
		doThrow(new DataIntegrityViolationException("Test")).when(repo).flush();
		UUID oid = entity1.getOid();

		assertThatThrownBy(() -> service.insert(dto1)).isInstanceOf(DataIntegrityViolationException.class);
		assertThatThrownBy(() -> service.deleteByOid(oid)).isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, UserServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogRoleChangesWhenFlushFails(CapturedOutput output) {
		Role role = Role.builder().oid(UUID.randomUUID()).build();
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(roleRepo.findById(role.getOid())).thenReturn(Optional.of(role));
		when(userRoleRepo.findUserRole(entity1.getOid(), role.getOid())).thenReturn(Optional.empty(),
				Optional.of(new UserRole()));
		doThrow(new DataIntegrityViolationException("Test")).when(userRoleRepo).flush();

		assertThatThrownBy(() -> service.assignRole(entity1.getOid(), role.getOid()))
				.isInstanceOf(DataIntegrityViolationException.class);
		assertThatThrownBy(() -> service.removeRole(entity1.getOid(), role.getOid()))
				.isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, UserServiceImpl.class);
	}
}
