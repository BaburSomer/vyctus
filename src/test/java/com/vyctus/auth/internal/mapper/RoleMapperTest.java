package com.vyctus.auth.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.internal.entity.Role;

class RoleMapperTest {

	private RoleMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(RoleMapper.class);
	}

	@Test
	void shouldMapRoleToDto() {
		Role entity = Role.builder().oid(UUID.randomUUID()).name("ADMIN").description("Administrator").version(3)
				.createdBy("The Tester").build();

		RoleDTO dto = mapper.toDto(entity);

		assertThat(dto.getOid()).isEqualTo(entity.getOid());
		assertThat(dto.getName()).isEqualTo("ADMIN");
		assertThat(dto.getDescription()).isEqualTo("Administrator");
		assertThat(dto.getVersion()).isEqualTo(3);
	}

	@Test
	void shouldMapDtoToRole() {
		RoleDTO dto = new RoleDTO();
		dto.setOid(UUID.randomUUID());
		dto.setName("USER");
		dto.setDescription("Standard user");
		dto.setVersion(1);

		Role entity = mapper.toEntity(dto);

		assertThat(entity.getOid()).isEqualTo(dto.getOid());
		assertThat(entity.getName()).isEqualTo("USER");
		assertThat(entity.getDescription()).isEqualTo("Standard user");
		assertThat(entity.getVersion()).isEqualTo(1);
		assertThat(entity.getCreated()).isNull();
		assertThat(entity.getCreatedBy()).isNull();
		assertThat(entity.getUpdated()).isNull();
		assertThat(entity.getUpdatedBy()).isNull();
	}

	@Test
	void shouldReturnNullWhenRoleIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}
}
