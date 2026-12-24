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

import com.vyctus.nutrition.api.model.FoodCategoryDTO;
import com.vyctus.nutrition.internal.entity.FoodCategory;
import com.vyctus.nutrition.internal.mapper.FoodCategoryMapper;
import com.vyctus.nutrition.internal.repository.FoodCategoryRepository;

@ExtendWith(MockitoExtension.class)
class FoodCategoryServiceImplTest {

	@Mock
	private FoodCategoryRepository repo;

	@Mock
	private FoodCategoryMapper mapper;

	@InjectMocks
	private FoodCategoryServiceImpl service;

	private FoodCategory first;
	private FoodCategory second;
	private FoodCategoryDTO firstDto;
	private FoodCategoryDTO secondDto;

	@BeforeEach
	void setUp() {
		this.first     = FoodCategory.builder().name("FRUITS").description("DESCR_FRUITS").enabled(true).build();
		this.second    = FoodCategory.builder().name("LEGUMES").description("DESCR_LEGUMES").enabled(true).build();
		this.firstDto  = FoodCategoryDTO.builder().name("FRUITS").description("DESCR_FRUITS").enabled(true).build();
		this.secondDto = FoodCategoryDTO.builder().name("LEGUMES").description("DESCR_LEGUMES").enabled(true).build();
	}

	@Test
	void shouldListFoodCategories() {
		when(repo.findAll()).thenReturn(List.of(first, second));
		when(mapper.toDto(first)).thenReturn(firstDto);
		when(mapper.toDto(second)).thenReturn(secondDto);

		assertThat(service.listFoodCategories()).containsExactly(firstDto, secondDto);
	}

	@Test
	void shouldFindFoodCategoryByName() {
		when(repo.findById("FRUITS")).thenReturn(Optional.of(first));
		when(mapper.toDto(first)).thenReturn(firstDto);

		assertThat(service.findFoodCategoryByName("FRUITS")).contains(firstDto);
	}

	@Test
	void shouldReturnEmptyWhenFoodCategoryDoesNotExist() {
		when(repo.findById("SWEETS")).thenReturn(Optional.empty());

		assertThat(service.findFoodCategoryByName("SWEETS")).isEmpty();
	}

	@Test
	void shouldAcceptEnabledFoodCategoryAsValid() {
		when(repo.findById("FRUITS")).thenReturn(Optional.of(first));

		assertThat(service.isValidFoodCategory("FRUITS")).isTrue();
	}

	@Test
	void shouldRejectDisabledFoodCategory() {
		first.setEnabled(false);
		when(repo.findById("FRUITS")).thenReturn(Optional.of(first));

		assertThat(service.isValidFoodCategory("FRUITS")).isFalse();
	}

	@Test
	void shouldRejectUnknownFoodCategory() {
		when(repo.findById("SWEETS")).thenReturn(Optional.empty());

		assertThat(service.isValidFoodCategory("SWEETS")).isFalse();
	}

	@Test
	void shouldRejectNullFoodCategoryWithoutRepositoryCall() {
		assertThat(service.isValidFoodCategory(null)).isFalse();
		verifyNoInteractions(repo);
	}

}
