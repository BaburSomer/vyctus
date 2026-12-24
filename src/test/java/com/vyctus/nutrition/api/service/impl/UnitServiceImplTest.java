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

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vyctus.nutrition.api.model.UnitDTO;
import com.vyctus.nutrition.api.model.UnitTypeDTO;
import com.vyctus.nutrition.internal.entity.Unit;
import com.vyctus.nutrition.internal.entity.UnitType;
import com.vyctus.nutrition.internal.mapper.UnitMapper;
import com.vyctus.nutrition.internal.mapper.UnitTypeMapper;
import com.vyctus.nutrition.internal.repository.UnitRepository;
import com.vyctus.nutrition.internal.repository.UnitTypeRepository;

@ExtendWith(MockitoExtension.class)
class UnitServiceImplTest {

	@Mock
	private UnitRepository unitRepo;

	@Mock
	private UnitTypeRepository unitTypeRepo;

	@Mock
	private UnitMapper unitMapper;

	@Mock
	private UnitTypeMapper unitTypeMapper;

	@InjectMocks
	private UnitServiceImpl service;

	private Unit gram;
	private Unit cup;
	private UnitDTO gramDto;
	private UnitDTO cupDto;

	@BeforeEach
	void setUp() {
		this.gram = Unit.builder().name("GRAM").unitType("MASS").toBaseFactor(BigDecimal.ONE).enabled(true).build();
		this.cup  = Unit.builder().name("CUP").unitType("VOLUME").toBaseFactor(new BigDecimal("240")).enabled(true).build();
		this.gramDto = UnitDTO.builder().name("GRAM").unitType("MASS").toBaseFactor(BigDecimal.ONE).enabled(true).build();
		this.cupDto  = UnitDTO.builder().name("CUP").unitType("VOLUME").toBaseFactor(new BigDecimal("240")).enabled(true).build();
	}

	@Test
	void shouldListUnitTypes() {
		UnitType mass = UnitType.builder().name("MASS").build();
		UnitTypeDTO massDto = UnitTypeDTO.builder().name("MASS").build();
		when(unitTypeRepo.findAll()).thenReturn(List.of(mass));
		when(unitTypeMapper.toDto(mass)).thenReturn(massDto);

		assertThat(service.listUnitTypes()).containsExactly(massDto);
	}

	@Test
	void shouldListUnits() {
		when(unitRepo.findAll()).thenReturn(List.of(gram, cup));
		when(unitMapper.toDto(gram)).thenReturn(gramDto);
		when(unitMapper.toDto(cup)).thenReturn(cupDto);

		assertThat(service.listUnits()).containsExactly(gramDto, cupDto);
	}

	@Test
	void shouldRetrieveUnitsForUnitType() {
		when(unitRepo.retrieveUnitsForUnitType("VOLUME")).thenReturn(List.of(cup));
		when(unitMapper.toDto(cup)).thenReturn(cupDto);

		assertThat(service.retrieveUnitsForUnitType("VOLUME")).containsExactly(cupDto);
	}

	@Test
	void shouldFindUnitByName() {
		when(unitRepo.findById("GRAM")).thenReturn(Optional.of(gram));
		when(unitMapper.toDto(gram)).thenReturn(gramDto);

		assertThat(service.findUnitByName("GRAM")).contains(gramDto);
	}

	@Test
	void shouldReturnEmptyWhenUnitDoesNotExist() {
		when(unitRepo.findById("HANDFUL")).thenReturn(Optional.empty());

		assertThat(service.findUnitByName("HANDFUL")).isEmpty();
	}

	@Test
	void shouldAcceptEnabledUnitAsValid() {
		when(unitRepo.findById("GRAM")).thenReturn(Optional.of(gram));

		assertThat(service.isValidUnit("GRAM")).isTrue();
	}

	@Test
	void shouldRejectDisabledUnit() {
		gram.setEnabled(false);
		when(unitRepo.findById("GRAM")).thenReturn(Optional.of(gram));

		assertThat(service.isValidUnit("GRAM")).isFalse();
	}

	@Test
	void shouldRejectUnknownUnit() {
		when(unitRepo.findById("HANDFUL")).thenReturn(Optional.empty());

		assertThat(service.isValidUnit("HANDFUL")).isFalse();
	}

	@Test
	void shouldRejectNullUnitWithoutRepositoryCall() {
		assertThat(service.isValidUnit(null)).isFalse();
		verifyNoInteractions(unitRepo);
	}

}
