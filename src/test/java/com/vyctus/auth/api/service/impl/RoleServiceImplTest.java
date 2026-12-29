/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service.impl;

import static com.vyctus.common.logging.LogAssertions.assertOnlyLogged;
import static com.vyctus.common.logging.LogAssertions.assertNothingLogged;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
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
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.auth.api.exception.RoleInUseException;
import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.internal.entity.Role;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.entity.UserRole;
import com.vyctus.auth.internal.mapper.RoleMapper;
import com.vyctus.auth.internal.mapper.UserMapper;
import com.vyctus.auth.internal.repository.RoleRepository;
import com.vyctus.auth.internal.repository.UserRoleRepository;

@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

	@Mock
	private RoleRepository repo;

	@Mock
	private RoleMapper mapper;

	@Mock
	private UserMapper userMapper;

	@Mock
	private UserRoleRepository userRoleRepo;

	@InjectMocks
	private RoleServiceImpl service;

	private Role role1;
	private Role role2;

	private RoleDTO dto1;
	private RoleDTO dto2;

	@BeforeEach
	void setUp() throws Exception {
		this.role1 = Role.builder().name("ADMIN").description("Administrator").oid(UUID.randomUUID()).createdBy("The Tester").version(3).build();
		this.role2 = Role.builder().name("USER").description("Standard user").oid(UUID.randomUUID()).createdBy("The Tester").build();

		this.dto1 = new RoleDTO();
		this.dto1.setOid(role1.getOid());
		this.dto1.setName(role1.getName());
		this.dto1.setDescription(role1.getDescription());

		this.dto2 = new RoleDTO();
		this.dto2.setOid(role2.getOid());
		this.dto2.setName(role2.getName());
		this.dto2.setDescription(role2.getDescription());

	}

	@Test
	void shouldReturnAllRoles() {

		when(repo.findAll()).thenReturn(List.of(role1, role2));
		when(mapper.toDto(role1)).thenReturn(dto1);
		when(mapper.toDto(role2)).thenReturn(dto2);

		List<RoleDTO> result = service.listRoles();

		assertThat(result).hasSize(2);
		assertThat(result).extracting(RoleDTO::getName).containsExactly("ADMIN", "USER");

		verify(repo).findAll();
	}

	@Test
	void shouldFindRoleByOid() {
		UUID uuid = role1.getOid();

		when(repo.findById(uuid)).thenReturn(Optional.of(role1));
		when(mapper.toDto(role1)).thenReturn(dto1);

		Optional<RoleDTO> result = service.findRoleByOid(uuid);

		assertThat(result).isPresent();
		assertThat(result.get().getName()).isEqualTo("ADMIN");
	}

	@Test
	void shouldReturnEmptyWhenRoleDoesNotExist() {
		UUID uuid = UUID.randomUUID();

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<RoleDTO> result = service.findRoleByOid(uuid);

		assertThat(result).isEmpty();
		verify(repo).findById(uuid);
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldInsertRole() {

		Role savedEntity = Role.builder().oid(role1.getOid()).name(role1.getName()).description(role1.getDescription()).build();

		RoleDTO expected = new RoleDTO();
		expected.setOid(dto1.getOid());
		expected.setName(dto1.getName());
		expected.setDescription(dto1.getDescription());

		when(mapper.toEntity(dto1)).thenReturn(role1);
		when(repo.save(role1)).thenReturn(savedEntity);
		when(mapper.toDto(savedEntity)).thenReturn(expected);

		RoleDTO result = service.insert(dto1);

		assertThat(result).isNotNull();
		assertThat(result.getOid()).isEqualTo(expected.getOid());
		assertThat(result.getName()).isEqualTo(expected.getName());
		assertThat(result.getDescription()).isEqualTo(expected.getDescription());

		verify(mapper).toEntity(dto1);
		verify(repo).save(role1);
		verify(mapper).toDto(savedEntity);
	}

	@Test
	void shouldUpdateRole() {

		UUID uuid = role1.getOid();

		RoleDTO input = new RoleDTO();
		input.setVersion(role1.getVersion());
		input.setName("SUPER_ADMIN");
		input.setDescription("Super Administrator");

		RoleDTO expected = new RoleDTO();
		expected.setOid(uuid);
		expected.setName(input.getName());
		expected.setDescription(input.getDescription());

		when(repo.findById(uuid)).thenReturn(Optional.of(role1));
		when(repo.save(role1)).thenReturn(role1);
		when(mapper.toDto(role1)).thenReturn(expected);

		Optional<RoleDTO> result = service.update(uuid, input);

		assertThat(result).isPresent();
		assertThat(result.get().getName()).isEqualTo("SUPER_ADMIN");
		assertThat(result.get().getDescription()).isEqualTo("Super Administrator");

		verify(repo).findById(uuid);
		verify(repo).save(role1);
		verify(mapper).toDto(role1);
	}

	@Test
	void shouldReturnEmptyWhenUpdatingNonExistingRole() {

		UUID uuid = UUID.randomUUID();

		RoleDTO input = new RoleDTO();
		input.setName("SUPER_ADMIN");

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<RoleDTO> result = service.update(uuid, input);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verify(repo, never()).save(any());
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldPatchRole() {

		UUID uuid = role1.getOid();

		role1.setName("ADMIN");
		role1.setDescription("Administrator");

		RoleDTO input = new RoleDTO();
		input.setVersion(role1.getVersion());
		input.setName("SUPER_ADMIN");
		// Description intentionally omitted.

		RoleDTO expected = new RoleDTO();
		expected.setOid(uuid);
		expected.setName("SUPER_ADMIN");
		expected.setDescription("Administrator");

		when(repo.findById(uuid)).thenReturn(Optional.of(role1));
		when(repo.save(role1)).thenReturn(role1);
		when(mapper.toDto(role1)).thenReturn(expected);

		Optional<RoleDTO> result = service.patchByOid(uuid, input);

		assertThat(result).isPresent();
		assertThat(result.get().getName()).isEqualTo("SUPER_ADMIN");
		assertThat(result.get().getDescription()).isEqualTo("Administrator");

		verify(repo).findById(uuid);
		verify(repo).save(role1);
		verify(mapper).toDto(role1);
	}

	@Test
	void shouldReturnEmptyWhenPatchingNonExistingRole() {

		UUID uuid = UUID.randomUUID();

		RoleDTO input = new RoleDTO();
		input.setName("SUPER_ADMIN");

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<RoleDTO> result = service.patchByOid(uuid, input);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verify(repo, never()).save(any());
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldDeleteRole() {

		UUID uuid = role1.getOid();

		when(repo.existsById(uuid)).thenReturn(true);

		Boolean result = service.deleteByOid(uuid);

		assertThat(result).isTrue();

		verify(repo).existsById(uuid);
		verify(repo).deleteById(uuid);
	}

	@Test
	void shouldReturnFalseWhenDeletingNonExistingRole() {

		UUID uuid = UUID.randomUUID();

		when(repo.existsById(uuid)).thenReturn(false);

		Boolean result = service.deleteByOid(uuid);

		assertThat(result).isFalse();

		verify(repo).existsById(uuid);
		verify(repo, never()).deleteById(any());
	}

	@Test
	void shouldRetrieveUsersForRole() {
		UUID roleOid = role1.getOid();

		User user1 = User.builder().firstName("Max").lastName("Sample").birthDate(Date.valueOf(LocalDate.of(1980, 1, 15))).height(new BigDecimal("169.3"))
				.createdBy("The Tester").build();
		User user2 = User.builder().firstName("Mia").lastName("Specimen").birthDate(Date.valueOf(LocalDate.of(1985, 3, 2))).height(new BigDecimal("163.3"))
				.createdBy("The Tester").build();

	    UserRole assignment1 = new UserRole();
	    assignment1.setRole(role1);
	    assignment1.setUser(user1);
	    UserRole assignment2 = new UserRole();
	    assignment2.setRole(role1);
	    assignment2.setUser(user2);

	    role1.getUserRoles().add(assignment1);
	    role1.getUserRoles().add(assignment2);

	    UserDTO dto1 = new UserDTO();
	    dto1.setOid(user1.getOid());

	    UserDTO dto2 = new UserDTO();
	    dto2.setOid(user2.getOid());

	    when(repo.findById(roleOid)).thenReturn(Optional.of(role1));
	    when(userMapper.toDto(user1)).thenReturn(dto1);
	    when(userMapper.toDto(user2)).thenReturn(dto2);
	    
	    List<UserDTO> result = service.retrieveUsersForRole(roleOid);

	    assertThat(result).hasSize(2);
	    assertThat(result)
	            .extracting(UserDTO::getOid)
	            .containsExactlyInAnyOrder(user1.getOid(), user2.getOid());

	    verify(repo).findById(roleOid);
	    verify(userMapper).toDto(user1);
	    verify(userMapper).toDto(user2);
	}
	
	@Test
	void shouldReturnEmptyListWhenRoleHasNoUsers() {

	    UUID uuid = role1.getOid();

	    when(repo.findById(uuid)).thenReturn(Optional.of(role1));

	    List<UserDTO> result = service.retrieveUsersForRole(uuid);

	    assertThat(result).isEmpty();

	    verify(repo).findById(uuid);
	    verifyNoInteractions(userMapper);
	}
	
	@Test
	void shouldReturnEmptyListWhenRoleDoesNotExist() {

	    UUID uuid = UUID.randomUUID();

	    when(repo.findById(uuid)).thenReturn(Optional.empty());

	    List<UserDTO> result = service.retrieveUsersForRole(uuid);

	    assertThat(result).isEmpty();

	    verify(repo).findById(uuid);
	    verifyNoInteractions(userMapper);
	}
	
	@Test
	void shouldPropagateExceptionWhenDeletingRoleWithAssignments() {

	    UUID uuid = role1.getOid();

	    when(repo.existsById(uuid)).thenReturn(true);

	    doThrow(new DataIntegrityViolationException("Foreign key constraint"))
	            .when(repo).deleteById(uuid);

	    assertThatThrownBy(() -> service.deleteByOid(uuid))
	            .isInstanceOf(DataIntegrityViolationException.class);

	    verify(repo).existsById(uuid);
	    verify(repo).deleteById(uuid);
	}

	@Test
	void shouldPatchAllGivenFieldsOfRole() {
		UUID uuid = role1.getOid();
		RoleDTO input = new RoleDTO();
		input.setVersion(role1.getVersion());
		input.setName("AUDITOR");
		input.setDescription("Reads everything");
		when(repo.findById(uuid)).thenReturn(Optional.of(role1));
		when(repo.save(role1)).thenReturn(role1);
		when(mapper.toDto(role1)).thenReturn(new RoleDTO());

		assertThat(service.patchByOid(uuid, input)).isPresent();

		assertThat(role1.getName()).isEqualTo("AUDITOR");
		assertThat(role1.getDescription()).isEqualTo("Reads everything");
	}

	@Test
	void shouldKeepAllFieldsWhenPatchingRoleWithEmptyInput() {
		UUID uuid = role1.getOid();
		RoleDTO input = new RoleDTO();
		input.setVersion(role1.getVersion());
		role1.setName("ADMIN");
		role1.setDescription("Administrator");
		when(repo.findById(uuid)).thenReturn(Optional.of(role1));
		when(repo.save(role1)).thenReturn(role1);
		when(mapper.toDto(role1)).thenReturn(new RoleDTO());

		assertThat(service.patchByOid(uuid, input)).isPresent();

		assertThat(role1.getName()).isEqualTo("ADMIN");
		assertThat(role1.getDescription()).isEqualTo("Administrator");
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectUpdateWhenVersionIsMissingOrNotCurrent(Integer version) {
		UUID uuid = role1.getOid();
		String before = role1.getName();
		RoleDTO input = new RoleDTO();
		input.setName("Outdated");
		input.setVersion(version);
		when(repo.findById(uuid)).thenReturn(Optional.of(role1));

		assertThatThrownBy(() -> service.update(uuid, input)).isInstanceOf(StaleVersionException.class);

		assertThat(role1.getName()).isEqualTo(before);
		verify(repo, never()).save(any());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectPatchWhenVersionIsMissingOrNotCurrent(Integer version) {
		UUID uuid = role1.getOid();
		String before = role1.getName();
		RoleDTO input = new RoleDTO();
		input.setName("Outdated");
		input.setVersion(version);
		when(repo.findById(uuid)).thenReturn(Optional.of(role1));

		assertThatThrownBy(() -> service.patchByOid(uuid, input)).isInstanceOf(StaleVersionException.class);

		assertThat(role1.getName()).isEqualTo(before);
		verify(repo, never()).save(any());
	}

	@Test
	void shouldThrowRoleInUseExceptionWhenDeletingAssignedRole() {
		UUID uuid = role1.getOid();
		when(repo.existsById(uuid)).thenReturn(true);
		when(userRoleRepo.existsByRoleOid(uuid)).thenReturn(true);

		assertThatThrownBy(() -> service.deleteByOid(uuid)).isInstanceOf(RoleInUseException.class)
				.hasMessageContaining(uuid.toString());

		verify(repo, never()).deleteById(any());
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogInsertedRole(CapturedOutput output) {
		UUID oid = role1.getOid();
		when(mapper.toEntity(dto1)).thenReturn(Role.builder().build());
		when(repo.save(any())).thenReturn(role1);

		service.insert(dto1);

		assertOnlyLogged(output, RoleServiceImpl.class, LogLevel.INFO, "Role " + oid + " inserted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogUpdatedRole(CapturedOutput output) {
		dto1.setVersion(role1.getVersion());
		when(repo.findById(role1.getOid())).thenReturn(Optional.of(role1));
		when(repo.save(role1)).thenReturn(role1);
		when(mapper.toDto(role1)).thenReturn(dto1);

		service.update(role1.getOid(), dto1);

		assertOnlyLogged(output, RoleServiceImpl.class, LogLevel.INFO, "Role " + role1.getOid() + " updated");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogPatchedRole(CapturedOutput output) {
		dto1.setVersion(role1.getVersion());
		when(repo.findById(role1.getOid())).thenReturn(Optional.of(role1));
		when(repo.save(role1)).thenReturn(role1);
		when(mapper.toDto(role1)).thenReturn(dto1);

		service.patchByOid(role1.getOid(), dto1);

		assertOnlyLogged(output, RoleServiceImpl.class, LogLevel.INFO, "Role " + role1.getOid() + " patched");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogDeletedRole(CapturedOutput output) {
		when(repo.existsById(role1.getOid())).thenReturn(true);

		service.deleteByOid(role1.getOid());

		assertOnlyLogged(output, RoleServiceImpl.class, LogLevel.INFO, "Role " + role1.getOid() + " deleted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogWhenNoRoleIsChanged(CapturedOutput output) {
		UUID unknown = UUID.randomUUID();
		when(repo.findById(unknown)).thenReturn(Optional.empty());
		when(repo.existsById(unknown)).thenReturn(false);
		when(repo.existsById(role1.getOid())).thenReturn(true);
		when(userRoleRepo.existsByRoleOid(role1.getOid())).thenReturn(true);

		service.update(unknown, dto1);
		service.patchByOid(unknown, dto1);
		service.deleteByOid(unknown);
		assertThatThrownBy(() -> service.deleteByOid(role1.getOid())).isInstanceOf(RoleInUseException.class);

		assertNothingLogged(output, RoleServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogInsertAndDeleteOfRoleWhenFlushFails(CapturedOutput output) {
		UUID oid = role1.getOid();
		when(mapper.toEntity(dto1)).thenReturn(role1);
		when(repo.save(role1)).thenReturn(role1);
		when(repo.existsById(oid)).thenReturn(true);
		doThrow(new DataIntegrityViolationException("Test")).when(repo).flush();

		assertThatThrownBy(() -> service.insert(dto1)).isInstanceOf(DataIntegrityViolationException.class);
		assertThatThrownBy(() -> service.deleteByOid(oid)).isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, RoleServiceImpl.class);
	}
}
