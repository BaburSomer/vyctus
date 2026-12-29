/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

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
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.common.api.exception.InvalidValueException;
import com.vyctus.common.api.exception.StaleVersionException;
import com.vyctus.diary.api.exception.UnknownUserException;
import com.vyctus.diary.api.model.HealthMetricDTO;
import com.vyctus.diary.internal.entity.HealthMetric;
import com.vyctus.diary.internal.mapper.HealthMetricMapper;
import com.vyctus.diary.internal.repository.HealthMetricRepository;

@ExtendWith(MockitoExtension.class)
class HealthMetricServiceImplTest {

	private static final Timestamp TIME_1 = Timestamp.valueOf(LocalDateTime.of(2026, 12, 20, 7, 30));
	private static final Timestamp TIME_2 = Timestamp.valueOf(LocalDateTime.of(2026, 12, 21, 7, 30));

	@Mock
	private HealthMetricRepository repo;

	@Mock
	private HealthMetricMapper mapper;

	@Mock
	private UserService userService;

	@InjectMocks
	private HealthMetricServiceImpl service;

	private UUID userOid;
	private UserDTO user;

	private HealthMetric metric;
	private HealthMetricDTO metricDto;

	@BeforeEach
	void setUp() {
		this.userOid = UUID.randomUUID();

		this.user = new UserDTO();
		this.user.setOid(userOid);
		this.user.setHeight(new BigDecimal("169.3"));

		this.metric = HealthMetric.builder().oid(UUID.randomUUID()).userOid(userOid).measurementTime(TIME_1)
				.weight(new BigDecimal("72.50")).bmi(new BigDecimal("25.29")).version(3).createdBy("The Tester").build();
		this.metricDto = HealthMetricDTO.builder().oid(metric.getOid()).userOid(userOid).measurementTime(TIME_1)
				.weight(new BigDecimal("72.50")).bmi(new BigDecimal("25.29")).build();
	}

	@Test
	void shouldFindHealthMetricByOid() {
		when(repo.findById(metric.getOid())).thenReturn(Optional.of(metric));
		when(mapper.toDto(metric)).thenReturn(metricDto);

		assertThat(service.findHealthMetricByOid(metric.getOid())).contains(metricDto);
	}

	@Test
	void shouldReturnEmptyWhenHealthMetricDoesNotExist() {
		UUID oid = UUID.randomUUID();
		when(repo.findById(oid)).thenReturn(Optional.empty());

		assertThat(service.findHealthMetricByOid(oid)).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldRetrieveHealthMetricsForUser() {
		when(repo.retrieveHealthMetricsForUser(userOid)).thenReturn(List.of(metric));
		when(mapper.toDto(metric)).thenReturn(metricDto);

		assertThat(service.retrieveHealthMetricsForUser(userOid)).containsExactly(metricDto);
	}

	@Test
	void shouldReturnEmptyListWhenUserHasNoHealthMetrics() {
		when(repo.retrieveHealthMetricsForUser(userOid)).thenReturn(List.of());

		assertThat(service.retrieveHealthMetricsForUser(userOid)).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldRetrieveClosestHealthMetricForUser() {
		when(repo.retrieveClosestHealthMetricForUser(userOid, TIME_2)).thenReturn(Optional.of(metric));
		when(mapper.toDto(metric)).thenReturn(metricDto);

		assertThat(service.retrieveClosestHealthMetricForUser(userOid, TIME_2)).contains(metricDto);
	}

	@Test
	void shouldReturnEmptyWhenNoClosestHealthMetricExists() {
		when(repo.retrieveClosestHealthMetricForUser(userOid, TIME_2)).thenReturn(Optional.empty());

		assertThat(service.retrieveClosestHealthMetricForUser(userOid, TIME_2)).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldInsertHealthMetricWithBmiCalculatedFromWeightAndUserHeight() {
		HealthMetricDTO input = HealthMetricDTO.builder().userOid(userOid).measurementTime(TIME_1)
				.weight(new BigDecimal("72.50")).bmi(new BigDecimal("99.99")).build();
		HealthMetric entity = HealthMetric.builder().userOid(userOid).measurementTime(TIME_1)
				.weight(new BigDecimal("72.50")).bmi(new BigDecimal("99.99")).build();

		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mapper.toEntity(input)).thenReturn(entity);
		when(repo.save(entity)).thenReturn(metric);
		when(mapper.toDto(metric)).thenReturn(metricDto);

		HealthMetricDTO result = service.insert(input);

		ArgumentCaptor<HealthMetric> saved = ArgumentCaptor.forClass(HealthMetric.class);
		verify(repo).save(saved.capture());
		assertThat(saved.getValue().getBmi()).isEqualByComparingTo("25.29");
		assertThat(result).isEqualTo(metricDto);
	}

	@Test
	void shouldThrowUnknownUserExceptionWhenInsertingHealthMetricForUnknownUser() {
		HealthMetricDTO input = HealthMetricDTO.builder().userOid(userOid).measurementTime(TIME_1)
				.weight(new BigDecimal("72.50")).build();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.insert(input))
				.isInstanceOf(UnknownUserException.class)
				.hasMessageContaining(userOid.toString());

		verify(repo, never()).save(any());
	}

	@Test
	void shouldUpdateWeightAndMeasurementTimeAndRecalculateBmi() {
		HealthMetricDTO input = HealthMetricDTO.builder().measurementTime(TIME_2).weight(new BigDecimal("70.00"))
				.version(3).build();
		when(repo.findById(metric.getOid())).thenReturn(Optional.of(metric));
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(repo.save(metric)).thenReturn(metric);
		when(mapper.toDto(metric)).thenReturn(metricDto);

		Optional<HealthMetricDTO> result = service.update(metric.getOid(), input);

		assertThat(result).contains(metricDto);
		assertThat(metric.getMeasurementTime()).isEqualTo(TIME_2);
		assertThat(metric.getWeight()).isEqualByComparingTo("70.00");
		assertThat(metric.getBmi()).isEqualByComparingTo("24.42");
		assertThat(metric.getUserOid()).isEqualTo(userOid);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(ints = { 2, 4 })
	void shouldRejectUpdateWhenVersionIsMissingOrNotCurrent(Integer version) {
		HealthMetricDTO input = HealthMetricDTO.builder().measurementTime(TIME_2).weight(new BigDecimal("70.00"))
				.version(version).build();
		when(repo.findById(metric.getOid())).thenReturn(Optional.of(metric));

		assertThatThrownBy(() -> service.update(metric.getOid(), input)).isInstanceOf(StaleVersionException.class);

		assertThat(metric.getWeight()).isEqualByComparingTo("72.50");
		verify(repo, never()).save(any());
	}

	@Test
	void shouldReturnEmptyWhenUpdatingNonExistingHealthMetric() {
		UUID oid = UUID.randomUUID();
		when(repo.findById(oid)).thenReturn(Optional.empty());

		assertThat(service.update(oid, metricDto)).isEmpty();
		verify(repo, never()).save(any());
		verifyNoInteractions(userService);
	}

	@Test
	void shouldDeleteHealthMetric() {
		when(repo.existsById(metric.getOid())).thenReturn(true);

		assertThat(service.deleteByOid(metric.getOid())).isTrue();
		verify(repo).deleteById(metric.getOid());
	}

	@Test
	void shouldReturnFalseWhenDeletingNonExistingHealthMetric() {
		UUID oid = UUID.randomUUID();
		when(repo.existsById(oid)).thenReturn(false);

		assertThat(service.deleteByOid(oid)).isFalse();
		verify(repo, never()).deleteById(any());
	}

	@ParameterizedTest
	@CsvSource({ ", missing", "0.00, too small", "-70.00, too small", "0.004, too small", "1000.01, too large" })
	void shouldRejectInsertWithInvalidWeight(BigDecimal weight, String problem) {
		HealthMetricDTO input = HealthMetricDTO.builder().userOid(userOid).measurementTime(TIME_1).weight(weight).build();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));

		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(InvalidValueException.class)
				.hasMessage("Invalid weight: the value is " + problem + ", it must be between 0.01 and 1000 kg");

		verify(repo, never()).save(any());
	}

	@ParameterizedTest
	@CsvSource({ ", missing", "0, too small", "1.68, too small", "300.01, too large" })
	void shouldRejectInsertWhenHeightOfUserIsUnusable(BigDecimal height, String problem) {
		user.setHeight(height);
		HealthMetricDTO input = HealthMetricDTO.builder().userOid(userOid).measurementTime(TIME_1)
				.weight(new BigDecimal("72.50")).build();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));

		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(InvalidValueException.class)
				.hasMessage("Invalid height of the user: the value is " + problem + ", it must be between 50 and 300 cm");

		verify(repo, never()).save(any());
	}

	@ParameterizedTest
	@CsvSource({ ", 169.3", "-70.00, 169.3", "70.00, 0" })
	void shouldRejectUpdateWithInvalidWeightOrHeightAndKeepMetric(BigDecimal weight, BigDecimal height) {
		user.setHeight(height);
		HealthMetricDTO input = HealthMetricDTO.builder().measurementTime(TIME_2).weight(weight).version(3).build();
		when(repo.findById(metric.getOid())).thenReturn(Optional.of(metric));
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));

		assertThatThrownBy(() -> service.update(metric.getOid(), input)).isInstanceOf(InvalidValueException.class);

		assertThat(metric.getMeasurementTime()).isEqualTo(TIME_1);
		assertThat(metric.getWeight()).isEqualByComparingTo("72.50");
		verify(repo, never()).save(any());
	}

	@Test
	void shouldThrowUnknownUserExceptionWhenInsertingHealthMetricWithoutUser() {
		HealthMetricDTO input = HealthMetricDTO.builder().measurementTime(TIME_1).weight(new BigDecimal("72.50")).build();

		assertThatThrownBy(() -> service.insert(input)).isInstanceOf(UnknownUserException.class);

		verifyNoInteractions(userService, repo);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogInsertedHealthMetric(CapturedOutput output) {
		UUID oid = UUID.randomUUID();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mapper.toEntity(metricDto)).thenReturn(metric);
		// Like JPA: a new entity gets its oid when it is saved.
		when(repo.save(metric)).thenAnswer(invocation -> {
			metric.setOid(oid);
			return metric;
		});

		service.insert(metricDto);

		assertOnlyLogged(output, HealthMetricServiceImpl.class, LogLevel.INFO, "Health metric " + oid + " inserted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogUpdatedHealthMetric(CapturedOutput output) {
		metricDto.setVersion(metric.getVersion());
		when(repo.findById(metric.getOid())).thenReturn(Optional.of(metric));
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(repo.save(metric)).thenReturn(metric);
		when(mapper.toDto(metric)).thenReturn(metricDto);

		service.update(metric.getOid(), metricDto);

		assertOnlyLogged(output, HealthMetricServiceImpl.class, LogLevel.INFO, "Health metric " + metric.getOid() + " updated");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldLogDeletedHealthMetric(CapturedOutput output) {
		when(repo.existsById(metric.getOid())).thenReturn(true);

		service.deleteByOid(metric.getOid());

		assertOnlyLogged(output, HealthMetricServiceImpl.class, LogLevel.INFO, "Health metric " + metric.getOid() + " deleted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogWhenNoHealthMetricIsChanged(CapturedOutput output) {
		UUID unknown = UUID.randomUUID();
		metricDto.setWeight(new BigDecimal("-70"));
		when(repo.findById(unknown)).thenReturn(Optional.empty());
		when(repo.existsById(unknown)).thenReturn(false);
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));

		service.update(unknown, metricDto);
		service.deleteByOid(unknown);
		assertThatThrownBy(() -> service.insert(metricDto)).isInstanceOf(InvalidValueException.class);

		assertNothingLogged(output, HealthMetricServiceImpl.class);
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogInsertAndDeleteOfHealthMetricWhenFlushFails(CapturedOutput output) {
		UUID oid = metric.getOid();
		when(userService.findUserByOid(userOid)).thenReturn(Optional.of(user));
		when(mapper.toEntity(metricDto)).thenReturn(metric);
		when(repo.save(metric)).thenReturn(metric);
		when(repo.existsById(oid)).thenReturn(true);
		doThrow(new DataIntegrityViolationException("Test")).when(repo).flush();

		assertThatThrownBy(() -> service.insert(metricDto)).isInstanceOf(DataIntegrityViolationException.class);
		assertThatThrownBy(() -> service.deleteByOid(oid)).isInstanceOf(DataIntegrityViolationException.class);

		assertNothingLogged(output, HealthMetricServiceImpl.class);
	}
}
