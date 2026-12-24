/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.nutrition.api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vyctus.nutrition.api.model.PreparationStateDTO;
import com.vyctus.nutrition.internal.entity.PreparationState;
import com.vyctus.nutrition.internal.mapper.PreparationStateMapper;
import com.vyctus.nutrition.internal.repository.PreparationStateRepository;

@ExtendWith(MockitoExtension.class)
class PreparationStateServiceImplTest {

	@Mock
	private PreparationStateRepository repo;

	@Mock
	private PreparationStateMapper mapper;

	@InjectMocks
	private PreparationStateServiceImpl service;

	private PreparationState first;
	private PreparationState second;
	private PreparationStateDTO firstDto;
	private PreparationStateDTO secondDto;

	@BeforeEach
	void setUp() {
		this.first     = PreparationState.builder().name("RAW").description("DESCR_RAW").enabled(true).build();
		this.second    = PreparationState.builder().name("BOILED").description("DESCR_BOILED").enabled(true).build();
		this.firstDto  = PreparationStateDTO.builder().name("RAW").description("DESCR_RAW").enabled(true).build();
		this.secondDto = PreparationStateDTO.builder().name("BOILED").description("DESCR_BOILED").enabled(true).build();
	}

	@Test
	void shouldListPreparationStates() {
		when(repo.findAll()).thenReturn(List.of(first, second));
		when(mapper.toDto(first)).thenReturn(firstDto);
		when(mapper.toDto(second)).thenReturn(secondDto);

		assertThat(service.listPreparationStates()).containsExactly(firstDto, secondDto);
	}

	@Test
	void shouldFindPreparationStateByName() {
		when(repo.findById("RAW")).thenReturn(Optional.of(first));
		when(mapper.toDto(first)).thenReturn(firstDto);

		assertThat(service.findPreparationStateByName("RAW")).contains(firstDto);
	}

	@Test
	void shouldReturnEmptyWhenPreparationStateDoesNotExist() {
		when(repo.findById("STEAMED")).thenReturn(Optional.empty());

		assertThat(service.findPreparationStateByName("STEAMED")).isEmpty();
	}

	@Test
	void shouldAcceptEnabledPreparationStateAsValid() {
		when(repo.findById("RAW")).thenReturn(Optional.of(first));

		assertThat(service.isValidPreparationState("RAW")).isTrue();
	}

	@Test
	void shouldRejectDisabledPreparationState() {
		first.setEnabled(false);
		when(repo.findById("RAW")).thenReturn(Optional.of(first));

		assertThat(service.isValidPreparationState("RAW")).isFalse();
	}

	@Test
	void shouldRejectUnknownPreparationState() {
		when(repo.findById("STEAMED")).thenReturn(Optional.empty());

		assertThat(service.isValidPreparationState("STEAMED")).isFalse();
	}

	@Test
	void shouldRejectNullPreparationStateWithoutRepositoryCall() {
		assertThat(service.isValidPreparationState(null)).isFalse();
		verifyNoInteractions(repo);
	}

}
