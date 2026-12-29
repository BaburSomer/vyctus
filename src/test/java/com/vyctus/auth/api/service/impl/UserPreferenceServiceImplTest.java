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
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.auth.api.model.EnergyUnit;
import com.vyctus.auth.api.model.MeasurementSystem;
import com.vyctus.auth.api.exception.InvalidLocaleException;
import com.vyctus.auth.api.exception.UnknownUserException;
import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.entity.UserPreference;
import com.vyctus.auth.internal.mapper.UserMapper;
import com.vyctus.auth.internal.mapper.UserPreferenceMapper;
import com.vyctus.auth.internal.repository.UserPreferenceRepository;
import com.vyctus.auth.internal.repository.UserRepository;
import com.vyctus.localization.api.service.LocaleService;

@ExtendWith(MockitoExtension.class)
class UserPreferenceServiceImplTest {

	@Mock
	private UserPreferenceRepository repo;

	@Mock
	private UserRepository userRepo;

	@Mock
	private UserPreferenceMapper mapper;

	@Mock
	private UserMapper userMapper;

	@Mock
	private LocaleService localeService;

	@InjectMocks
	private UserPreferenceServiceImpl service;

	private User user1;
	private User user2;

	private UserPreference entity1;
	private UserPreference entity2;

	private UserPreferenceDTO dto1;
	private UserPreferenceDTO dto2;

	@BeforeEach
	void setUp() throws Exception {

		this.user1 = User.builder().firstName("Max").lastName("Sample").birthDate(Date.valueOf(LocalDate.of(1980, 1, 15))).height(new BigDecimal("169.3"))
				.createdBy("The Tester").oid(UUID.randomUUID()).build();
		this.user2 = User.builder().firstName("Mia").lastName("Sample").birthDate(Date.valueOf(LocalDate.of(1985, 3, 2))).height(new BigDecimal("163.3"))
				.createdBy("The Tester").oid(UUID.randomUUID()).build();

		this.entity1 = UserPreference.builder().energyUnit(EnergyUnit.KCAL).localeId("tr").measurementSystem(MeasurementSystem.METRIC).timezone("GMT+3").user(user1)
				.oid(UUID.randomUUID()).createdBy("The Tester").version(3).build();
		this.entity2 = UserPreference.builder().energyUnit(EnergyUnit.KJ).localeId("en").measurementSystem(MeasurementSystem.IMPERIAL).timezone("GMT+0").user(user2)
				.oid(UUID.randomUUID()).createdBy("The Tester").build();

		this.dto1 = new UserPreferenceDTO();
		this.dto1.setOid(entity1.getOid());
		this.dto1.setEnergyUnit(entity1.getEnergyUnit());
		this.dto1.setLocaleId(entity1.getLocaleId());
		this.dto1.setMeasurementSystem(entity1.getMeasurementSystem());
		this.dto1.setTimezone(entity1.getTimezone());
		this.dto1.setUserOid(entity1.getUser().getOid());

		this.dto2 = new UserPreferenceDTO();
		this.dto2.setOid(entity2.getOid());
		this.dto2.setEnergyUnit(entity2.getEnergyUnit());
		this.dto2.setLocaleId(entity2.getLocaleId());
		this.dto2.setMeasurementSystem(entity2.getMeasurementSystem());
		this.dto2.setTimezone(entity2.getTimezone());
		this.dto2.setUserOid(entity2.getUser().getOid());

	}

	@Test
	void shouldReturnAllUserPreferences() {
		when(repo.findAll()).thenReturn(List.of(entity1, entity2));
		when(mapper.toDto(entity1)).thenReturn(dto1);
		when(mapper.toDto(entity2)).thenReturn(dto2);

		List<UserPreferenceDTO> result = this.service.listUserPreferences();

		assertThat(result).hasSize(2);
		assertThat(result).extracting(UserPreferenceDTO::getOid).containsExactlyInAnyOrder(entity1.getOid(), entity2.getOid());

		verify(repo).findAll();
	}

	@Test
	void shouldFindUserPreferenceByOid() {
		UUID uuid = entity1.getOid();

		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(mapper.toDto(entity1)).thenReturn(dto1);

		Optional<UserPreferenceDTO> result = service.findUserPreferenceByOid(uuid);

		assertThat(result).isPresent();
		assertThat(result.get().getLocaleId()).isEqualTo(entity1.getLocaleId());
		assertThat(result.get().getUserOid()).isEqualTo(entity1.getUser().getOid());

		verify(repo).findById(uuid);
	}

	@Test
	void shouldReturnEmptyWhenUserPreferenceDoesNotExist() {
		UUID uuid = UUID.randomUUID();

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<UserPreferenceDTO> result = service.findUserPreferenceByOid(uuid);

		assertThat(result).isEmpty();
		verify(repo).findById(uuid);
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldInsertUserPreference() {
		UserPreference savedEntity = UserPreference.builder().oid(entity1.getOid()).user(entity1.getUser()).localeId(entity1.getLocaleId()).build();

		UserPreferenceDTO expected = new UserPreferenceDTO();
		expected.setOid(dto1.getOid());
		expected.setUserOid(dto1.getUserOid());
		expected.setLocaleId(dto1.getLocaleId());

		when(localeService.isValidLocale("tr")).thenReturn(true);
		when(userRepo.findById(user1.getOid())).thenReturn(Optional.of(user1));
		when(mapper.toEntity(dto1)).thenReturn(entity1);
		when(repo.save(entity1)).thenReturn(savedEntity);
		when(mapper.toDto(savedEntity)).thenReturn(expected);

		UserPreferenceDTO result = service.insert(dto1);

		assertThat(result).isNotNull();
		assertThat(result.getOid()).isEqualTo(expected.getOid());
		assertThat(result.getUserOid()).isEqualTo(expected.getUserOid());
		assertThat(result.getLocaleId()).isEqualTo(expected.getLocaleId());

		verify(localeService).isValidLocale("tr");
		verify(mapper).toEntity(dto1);
		verify(repo).save(entity1);
		verify(mapper).toDto(savedEntity);
	}

	@Test
	void shouldThrowUnknownUserExceptionWhenInsertingUserPreferenceForUnknownUser() {
		when(localeService.isValidLocale("tr")).thenReturn(true);
		when(userRepo.findById(dto1.getUserOid())).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.insert(dto1))
				.isInstanceOf(UnknownUserException.class)
				.hasMessageContaining(dto1.getUserOid().toString());

		verify(repo, never()).save(any());
	}

	@Test
	void shouldThrowInvalidLocaleExceptionWhenInsertingUserPreferenceWithInvalidLocale() {
		dto1.setLocaleId("xx");

		when(localeService.isValidLocale("xx")).thenReturn(false);

		assertThatThrownBy(() -> service.insert(dto1))
				.isInstanceOf(InvalidLocaleException.class)
				.hasMessageContaining("xx");

		verify(localeService).isValidLocale("xx");
		verify(repo, never()).save(any());
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldUpdateUserPreference() {

		UUID uuid = entity1.getOid();

		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setVersion(entity1.getVersion());
		input.setUserOid(dto1.getUserOid());
		input.setLocaleId(dto1.getLocaleId());

		UserPreferenceDTO expected = new UserPreferenceDTO();
		expected.setOid(uuid);
		expected.setUserOid(input.getUserOid());
		expected.setLocaleId(input.getLocaleId());

		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(expected);

		Optional<UserPreferenceDTO> result = service.update(uuid, input);

		assertThat(result).isPresent();
		assertThat(result.get().getUserOid()).isEqualTo(entity1.getUser().getOid());
		assertThat(result.get().getLocaleId()).isEqualTo(entity1.getLocaleId());

		verify(repo).findById(uuid);
		verify(repo).save(entity1);
		verify(mapper).toDto(entity1);
	}

	@Test
	void shouldReturnEmptyWhenUpdatingNonExistingUserPreference() {

		UUID uuid = UUID.randomUUID();

		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setUserOid(dto1.getUserOid());

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<UserPreferenceDTO> result = service.update(uuid, input);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verify(repo, never()).save(any());
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldDeleteUserPreference() {

		UUID uuid = entity1.getOid();

		when(repo.existsById(uuid)).thenReturn(true);

		Boolean result = service.deleteByOid(uuid);

		assertThat(result).isTrue();

		verify(repo).existsById(uuid);
		verify(repo).deleteById(uuid);
	}

	@Test
	void shouldReturnFalseWhenDeletingNonExistingUserPreference() {

		UUID uuid = UUID.randomUUID();

		when(repo.existsById(uuid)).thenReturn(false);

		Boolean result = service.deleteByOid(uuid);

		assertThat(result).isFalse();

		verify(repo).existsById(uuid);
		verify(repo, never()).deleteById(any());
	}

	@Test
	void shouldPatchUserPreference() {

		UUID uuid = entity1.getOid();

		entity1.setMeasurementSystem(MeasurementSystem.METRIC);
		entity1.setTimezone("GMT-TEST");

		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setVersion(entity1.getVersion());
		input.setMeasurementSystem(MeasurementSystem.IMPERIAL);
		// Timezone intentionally omitted.

		UserPreferenceDTO expected = new UserPreferenceDTO();
		expected.setOid(uuid);
		expected.setMeasurementSystem(MeasurementSystem.IMPERIAL);
		expected.setTimezone("GMT-TEST");

		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(expected);

		Optional<UserPreferenceDTO> result = service.patchByOid(uuid, input);

		assertThat(result).isPresent();
		assertThat(result.get().getMeasurementSystem()).isEqualTo(MeasurementSystem.IMPERIAL);
		assertThat(result.get().getTimezone()).isEqualTo("GMT-TEST");

		verify(repo).findById(uuid);
		verify(repo).save(entity1);
		verify(mapper).toDto(entity1);
	}

	@Test
	void shouldReturnEmptyWhenPatchingNonExistingUserPreference() {

		UUID uuid = UUID.randomUUID();

		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setMeasurementSystem(MeasurementSystem.METRIC);

		when(repo.findById(uuid)).thenReturn(Optional.empty());

		Optional<UserPreferenceDTO> result = service.patchByOid(uuid, input);

		assertThat(result).isEmpty();

		verify(repo).findById(uuid);
		verify(repo, never()).save(any());
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldRetrieveUserPreferencesForUser() {

		UUID userOid = entity1.getOid();

		UserPreference preference1 = new UserPreference();
		preference1.setOid(UUID.randomUUID());
		preference1.setUser(user1);
		preference1.setLocaleId("tr");

		UserPreference preference2 = new UserPreference();
		preference2.setOid(UUID.randomUUID());
		preference2.setUser(user1);
		preference2.setLocaleId("de");

		UserPreferenceDTO dto1 = new UserPreferenceDTO();
		dto1.setOid(preference1.getOid());
		dto1.setUserOid(user1.getOid());
		dto1.setLocaleId("en");

		UserPreferenceDTO dto2 = new UserPreferenceDTO();
		dto2.setOid(preference2.getOid());
		dto2.setUserOid(user1.getOid());
		dto2.setLocaleId("de");

		when(repo.retrieveUserPreferencesForUser(userOid)).thenReturn(List.of(preference1, preference2));
		when(mapper.toDto(preference1)).thenReturn(dto1);
		when(mapper.toDto(preference2)).thenReturn(dto2);

		List<UserPreferenceDTO> result = service.retrieveUserPreferencesForUser(userOid);

		assertThat(result).hasSize(2);
		assertThat(result).extracting(UserPreferenceDTO::getLocaleId).containsExactly("en", "de");

		verify(repo).retrieveUserPreferencesForUser(userOid);
		verify(mapper).toDto(preference1);
		verify(mapper).toDto(preference2);
	}
	
	@Test
	void shouldReturnEmptyListWhenUserHasNoUserPreference() {

	    UUID userOid = UUID.randomUUID();

	    when(repo.retrieveUserPreferencesForUser(userOid))
	            .thenReturn(List.of());

	    List<UserPreferenceDTO> result =
	            service.retrieveUserPreferencesForUser(userOid);

	    assertThat(result).isEmpty();

	    verify(repo).retrieveUserPreferencesForUser(userOid);
	    verifyNoInteractions(mapper);
	}
	
	@Test
	void shouldReturnEmptyListWhenUserPreferenceDoesNotExist() {

	    UUID oid = UUID.randomUUID();

	    when(repo.findById(oid))
	            .thenReturn(Optional.empty());

	    Optional<UserPreferenceDTO> result =
	            service.findUserPreferenceByOid(oid);

	    assertThat(result).isEmpty();

	    verify(repo).findById(oid);
	    verifyNoInteractions(mapper);
	}

	@Test
	void shouldPatchAllGivenFieldsOfUserPreference() {
		UUID uuid = entity1.getOid();
		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setVersion(entity1.getVersion());
		input.setTimezone("Europe/Berlin");
		input.setMeasurementSystem(MeasurementSystem.IMPERIAL);
		input.setEnergyUnit(EnergyUnit.KJ);
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(new UserPreferenceDTO());

		assertThat(service.patchByOid(uuid, input)).isPresent();

		assertThat(entity1.getTimezone()).isEqualTo("Europe/Berlin");
		assertThat(entity1.getMeasurementSystem()).isEqualTo(MeasurementSystem.IMPERIAL);
		assertThat(entity1.getEnergyUnit()).isEqualTo(EnergyUnit.KJ);
	}

	@Test
	void shouldKeepAllFieldsWhenPatchingUserPreferenceWithEmptyInput() {
		UUID uuid = entity1.getOid();
		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setVersion(entity1.getVersion());
		entity1.setTimezone("Europe/Istanbul");
		entity1.setMeasurementSystem(MeasurementSystem.METRIC);
		entity1.setEnergyUnit(EnergyUnit.KCAL);
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(new UserPreferenceDTO());

		assertThat(service.patchByOid(uuid, input)).isPresent();

		assertThat(entity1.getTimezone()).isEqualTo("Europe/Istanbul");
		assertThat(entity1.getMeasurementSystem()).isEqualTo(MeasurementSystem.METRIC);
		assertThat(entity1.getEnergyUnit()).isEqualTo(EnergyUnit.KCAL);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectUpdateWhenVersionIsMissingOrNotCurrent(Integer version) {
		UUID uuid = entity1.getOid();
		String before = entity1.getTimezone();
		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setTimezone("Outdated");
		input.setVersion(version);
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));

		assertThatThrownBy(() -> service.update(uuid, input)).isInstanceOf(StaleVersionException.class);

		assertThat(entity1.getTimezone()).isEqualTo(before);
		verify(repo, never()).save(any());
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectPatchWhenVersionIsMissingOrNotCurrent(Integer version) {
		UUID uuid = entity1.getOid();
		String before = entity1.getTimezone();
		UserPreferenceDTO input = new UserPreferenceDTO();
		input.setTimezone("Outdated");
		input.setVersion(version);
		when(repo.findById(uuid)).thenReturn(Optional.of(entity1));

		assertThatThrownBy(() -> service.patchByOid(uuid, input)).isInstanceOf(StaleVersionException.class);

		assertThat(entity1.getTimezone()).isEqualTo(before);
		verify(repo, never()).save(any());
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogInsertedUserPreference(CapturedOutput output) {
		UUID oid = entity1.getOid();
		when(localeService.isValidLocale("tr")).thenReturn(true);
		when(userRepo.findById(user1.getOid())).thenReturn(Optional.of(user1));
		when(mapper.toEntity(dto1)).thenReturn(UserPreference.builder().build());
		when(repo.save(any())).thenReturn(entity1);

		service.insert(dto1);

		assertOnlyLogged(output, UserPreferenceServiceImpl.class, LogLevel.INFO, "User preference " + oid + " inserted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogUpdatedUserPreference(CapturedOutput output) {
		dto1.setVersion(entity1.getVersion());
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		service.update(entity1.getOid(), dto1);

		assertOnlyLogged(output, UserPreferenceServiceImpl.class, LogLevel.INFO, "User preference " + entity1.getOid() + " updated");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogPatchedUserPreference(CapturedOutput output) {
		dto1.setVersion(entity1.getVersion());
		when(repo.findById(entity1.getOid())).thenReturn(Optional.of(entity1));
		when(repo.save(entity1)).thenReturn(entity1);
		when(mapper.toDto(entity1)).thenReturn(dto1);

		service.patchByOid(entity1.getOid(), dto1);

		assertOnlyLogged(output, UserPreferenceServiceImpl.class, LogLevel.INFO, "User preference " + entity1.getOid() + " patched");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogDeletedUserPreference(CapturedOutput output) {
		when(repo.existsById(entity1.getOid())).thenReturn(true);

		service.deleteByOid(entity1.getOid());

		assertOnlyLogged(output, UserPreferenceServiceImpl.class, LogLevel.INFO, "User preference " + entity1.getOid() + " deleted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogWhenNoUserPreferenceIsChanged(CapturedOutput output) {
		UUID unknown = UUID.randomUUID();
		when(repo.findById(unknown)).thenReturn(Optional.empty());
		when(repo.existsById(unknown)).thenReturn(false);
		when(localeService.isValidLocale("tr")).thenReturn(false);

		service.update(unknown, dto1);
		service.patchByOid(unknown, dto1);
		service.deleteByOid(unknown);
		assertThatThrownBy(() -> service.insert(dto1)).isInstanceOf(InvalidLocaleException.class);

		assertNothingLogged(output, UserPreferenceServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogInsertAndDeleteOfUserPreferenceWhenFlushFails(CapturedOutput output) {
		UUID oid = entity1.getOid();
		when(localeService.isValidLocale("tr")).thenReturn(true);
		when(userRepo.findById(user1.getOid())).thenReturn(Optional.of(user1));
		when(mapper.toEntity(dto1)).thenReturn(entity1);
		when(repo.save(entity1)).thenReturn(entity1);
		when(repo.existsById(oid)).thenReturn(true);
		doThrow(new DataIntegrityViolationException("Test")).when(repo).flush();

		assertThatThrownBy(() -> service.insert(dto1)).isInstanceOf(DataIntegrityViolationException.class);
		assertThatThrownBy(() -> service.deleteByOid(oid)).isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, UserPreferenceServiceImpl.class);
	}
}
