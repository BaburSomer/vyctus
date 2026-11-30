/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.api.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.internal.entity.Role;
import com.vyctus.auth.internal.mapper.RoleMapper;
import com.vyctus.auth.internal.repository.RoleRepository;

@ExtendWith(MockitoExtension.class)
class RoleServiceImplTest {

	@Mock
	private RoleRepository repository;

	@Mock
	private RoleMapper mapper;

	@InjectMocks
	private RoleServiceImpl service;

	@BeforeEach
	void setUp() throws Exception {
	}

	@Test
	void shouldReturnAllRoles() {
		Role role1 = Role.builder().name("ADMIN").description("Administrator").build();
		Role role2 = Role.builder().name("USER").description("Standard user").build();

		RoleDTO dto1 = new RoleDTO();
		dto1.setName("ADMIN");

		RoleDTO dto2 = new RoleDTO();
		dto2.setName("USER");

		when(repository.findAll()).thenReturn(List.of(role1, role2));
		when(mapper.toDto(role1)).thenReturn(dto1);
		when(mapper.toDto(role2)).thenReturn(dto2);
		
		List<RoleDTO> result = service.listRoles();

		assertThat(result).hasSize(2);
		assertThat(result).extracting(RoleDTO::getName).containsExactly("ADMIN", "USER");

		verify(repository).findAll();
	}
}