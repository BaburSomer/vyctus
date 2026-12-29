package com.vyctus.auth.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.auth.api.model.RoleDTO;
import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.internal.entity.Role;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.entity.UserRole;

class UserMapperTest {

	private static final Date BIRTH_DATE = Date.valueOf(LocalDate.of(1980, 1, 15));

	private UserMapper mapper;

	private User user;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(UserMapper.class);

		this.user = User.builder().oid(UUID.randomUUID()).firstName("Max").lastName("Sample").birthDate(BIRTH_DATE)
				.height(new BigDecimal("169.3")).version(2).createdBy("The Tester").build();
	}

	@Test
	void shouldMapUserToDto() {
		UserDTO dto = mapper.toDto(user);

		assertThat(dto.getOid()).isEqualTo(user.getOid());
		assertThat(dto.getFirstName()).isEqualTo("Max");
		assertThat(dto.getLastName()).isEqualTo("Sample");
		assertThat(dto.getBirthDate()).isEqualTo(BIRTH_DATE);
		assertThat(dto.getHeight()).isEqualByComparingTo("169.3");
		assertThat(dto.getVersion()).isEqualTo(2);
		assertThat(dto.getRoles()).isEmpty();
	}

	@Test
	void shouldMapUserToDtoWithRoles() {
		Role admin = Role.builder().oid(UUID.randomUUID()).name("ADMIN").description("Administrator").build();
		Role member = Role.builder().oid(UUID.randomUUID()).name("USER").description("Standard user").build();
		user.addRole(admin);
		user.addRole(member);

		UserDTO dto = mapper.toDto(user);

		assertThat(dto.getRoles()).extracting(RoleDTO::getOid, RoleDTO::getName, RoleDTO::getDescription)
				.containsExactlyInAnyOrder(
						tuple(admin.getOid(), "ADMIN", "Administrator"),
						tuple(member.getOid(), "USER", "Standard user"));
	}

	@Test
	void shouldMapVersionOfRoleNotOfUserRole() {
		user.addRole(Role.builder().oid(UUID.randomUUID()).name("ADMIN").version(5).build());
		user.getUserRoles().iterator().next().setVersion(1);

		UserDTO dto = mapper.toDto(user);

		assertThat(dto.getRoles()).singleElement().satisfies(role -> assertThat(role.getVersion()).isEqualTo(5));
	}

	@Test
	void shouldMapDtoToUser() {
		UserDTO dto = new UserDTO();
		dto.setOid(UUID.randomUUID());
		dto.setFirstName("Max");
		dto.setLastName("Sample");
		dto.setBirthDate(BIRTH_DATE);
		dto.setHeight(new BigDecimal("169.3"));
		dto.setVersion(2);

		User entity = mapper.toEntity(dto);

		assertThat(entity.getOid()).isEqualTo(dto.getOid());
		assertThat(entity.getFirstName()).isEqualTo("Max");
		assertThat(entity.getLastName()).isEqualTo("Sample");
		assertThat(entity.getBirthDate()).isEqualTo(BIRTH_DATE);
		assertThat(entity.getHeight()).isEqualByComparingTo("169.3");
		assertThat(entity.getVersion()).isEqualTo(2);
		assertThat(entity.getCreated()).isNull();
		assertThat(entity.getCreatedBy()).isNull();
		assertThat(entity.getUpdated()).isNull();
		assertThat(entity.getUpdatedBy()).isNull();
	}

	@Test
	void shouldMapMiddleNameUsernameAndEmail() {
		user.setMiddleName("Augusta");
		user.setUsername("MaxSample");
		user.setEmail("max@example.com");

		UserDTO dto = mapper.toDto(user);
		User entity = mapper.toEntity(dto);

		assertThat(dto).extracting(UserDTO::getMiddleName, UserDTO::getUsername, UserDTO::getEmail)
				.containsExactly("Augusta", "MaxSample", "max@example.com");
		assertThat(entity).extracting(User::getMiddleName, User::getUsername, User::getEmail)
				.containsExactly("Augusta", "MaxSample", "max@example.com");
	}

	@Test
	void shouldMapUserRoleToRoleDtoWhenRoleIsMissing() {
		RoleDTO dto = mapper.userRoleToRoleDto(new UserRole());

		assertThat(dto.getOid()).isNull();
		assertThat(dto.getName()).isNull();
		assertThat(dto.getDescription()).isNull();
	}

	@Test
	void shouldReturnNullWhenInputIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
		assertThat(mapper.userRoleToRoleDto(null)).isNull();
	}
}
