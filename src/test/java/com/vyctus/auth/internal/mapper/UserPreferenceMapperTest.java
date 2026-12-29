/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.auth.api.model.EnergyUnit;
import com.vyctus.auth.api.model.MeasurementSystem;
import com.vyctus.auth.api.model.UserPreferenceDTO;
import com.vyctus.auth.internal.entity.User;
import com.vyctus.auth.internal.entity.UserPreference;

class UserPreferenceMapperTest {

	private UserPreferenceMapper mapper;

	private User user;

	@BeforeEach
	void setUp() throws Exception {
		this.mapper = Mappers.getMapper(UserPreferenceMapper.class);

		this.user = User.builder().oid(UUID.randomUUID()).firstName("Max").lastName("Sample")
				.birthDate(Date.valueOf(LocalDate.of(1980, 1, 15))).height(new BigDecimal("169.3")).createdBy("The Tester").build();
	}

	@Test
	void shouldMapUserPreferenceToDto() {
		UserPreference entity = UserPreference.builder().oid(UUID.randomUUID()).user(user).localeId("tr").timezone("GMT+3")
				.measurementSystem(MeasurementSystem.METRIC).energyUnit(EnergyUnit.KCAL).version(2).createdBy("The Tester").build();

		UserPreferenceDTO dto = mapper.toDto(entity);

		assertThat(dto.getOid()).isEqualTo(entity.getOid());
		assertThat(dto.getUserOid()).isEqualTo(user.getOid());
		assertThat(dto.getLocaleId()).isEqualTo("tr");
		assertThat(dto.getTimezone()).isEqualTo("GMT+3");
		assertThat(dto.getMeasurementSystem()).isEqualTo(MeasurementSystem.METRIC);
		assertThat(dto.getEnergyUnit()).isEqualTo(EnergyUnit.KCAL);
		assertThat(dto.getVersion()).isEqualTo(2);
	}

	@Test
	void shouldMapDtoToUserPreferenceWithUserReference() {
		UserPreferenceDTO dto = UserPreferenceDTO.builder().userOid(user.getOid()).localeId("en").timezone("GMT+0")
				.measurementSystem(MeasurementSystem.IMPERIAL).energyUnit(EnergyUnit.KJ).build();

		UserPreference entity = mapper.toEntity(dto);

		assertThat(entity.getUser()).isNotNull();
		assertThat(entity.getUser().getOid()).isEqualTo(user.getOid());
		assertThat(entity.getLocaleId()).isEqualTo("en");
		assertThat(entity.getTimezone()).isEqualTo("GMT+0");
		assertThat(entity.getMeasurementSystem()).isEqualTo(MeasurementSystem.IMPERIAL);
		assertThat(entity.getEnergyUnit()).isEqualTo(EnergyUnit.KJ);
		assertThat(entity.getCreated()).isNull();
		assertThat(entity.getCreatedBy()).isNull();
	}

	@Test
	void shouldReturnNullWhenUserPreferenceIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}
}
