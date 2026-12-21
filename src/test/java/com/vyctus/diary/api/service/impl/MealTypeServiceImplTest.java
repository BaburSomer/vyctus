/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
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

import com.vyctus.diary.api.model.MealTypeDTO;
import com.vyctus.diary.internal.entity.MealType;
import com.vyctus.diary.internal.mapper.MealTypeMapper;
import com.vyctus.diary.internal.repository.MealTypeRepository;

@ExtendWith(MockitoExtension.class)
class MealTypeServiceImplTest {

	@Mock
	private MealTypeRepository repo;

	@Mock
	private MealTypeMapper mapper;

	@InjectMocks
	private MealTypeServiceImpl service;

	private MealType breakfast;
	private MealType lunch;

	private MealTypeDTO breakfastDto;
	private MealTypeDTO lunchDto;

	@BeforeEach
	void setUp() {
		this.breakfast = MealType.builder().name("BREAKFAST").description("DESCR_BREAKFAST").build();
		this.lunch     = MealType.builder().name("LUNCH").description("DESCR_LUNCH").build();

		this.breakfastDto = MealTypeDTO.builder().name("BREAKFAST").description("DESCR_BREAKFAST").build();
		this.lunchDto     = MealTypeDTO.builder().name("LUNCH").description("DESCR_LUNCH").build();
	}

	@Test
	void shouldListMealTypes() {
		when(repo.findAll()).thenReturn(List.of(breakfast, lunch));
		when(mapper.toDto(breakfast)).thenReturn(breakfastDto);
		when(mapper.toDto(lunch)).thenReturn(lunchDto);

		List<MealTypeDTO> result = service.listMealTypes();

		assertThat(result).extracting(MealTypeDTO::getName).containsExactly("BREAKFAST", "LUNCH");
		verify(repo).findAll();
	}

	@Test
	void shouldReturnEmptyListWhenNoMealTypesExist() {
		when(repo.findAll()).thenReturn(List.of());

		assertThat(service.listMealTypes()).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldFindMealTypeByName() {
		when(repo.findById("BREAKFAST")).thenReturn(Optional.of(breakfast));
		when(mapper.toDto(breakfast)).thenReturn(breakfastDto);

		Optional<MealTypeDTO> result = service.findMealTypeByName("BREAKFAST");

		assertThat(result).contains(breakfastDto);
	}

	@Test
	void shouldReturnEmptyWhenMealTypeDoesNotExist() {
		when(repo.findById("BRUNCH")).thenReturn(Optional.empty());

		assertThat(service.findMealTypeByName("BRUNCH")).isEmpty();
		verifyNoInteractions(mapper);
	}

	@Test
	void shouldConfirmValidMealType() {
		when(repo.existsById("LUNCH")).thenReturn(true);

		assertThat(service.isValidMealType("LUNCH")).isTrue();
	}

	@Test
	void shouldRejectUnknownMealType() {
		when(repo.existsById("BRUNCH")).thenReturn(false);

		assertThat(service.isValidMealType("BRUNCH")).isFalse();
	}

	@Test
	void shouldRejectNullMealTypeWithoutQueryingRepository() {
		assertThat(service.isValidMealType(null)).isFalse();
		verifyNoInteractions(repo);
	}

}
