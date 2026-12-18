/**
 * @Autor: 	 Babür Somer
 * @Date:	 18.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import com.vyctus.diary.api.model.HealthMetricDTO;
import com.vyctus.diary.internal.entity.HealthMetric;

class HealthMetricMapperTest {

	private static final Timestamp MEASUREMENT_TIME = Timestamp.valueOf(LocalDateTime.of(2026, 12, 18, 7, 30));

	private HealthMetricMapper mapper;

	@BeforeEach
	void setUp() {
		this.mapper = Mappers.getMapper(HealthMetricMapper.class);
	}

	@Test
	void shouldMapHealthMetricToDto() {
		UUID userOid = UUID.randomUUID();
		HealthMetric entity = HealthMetric.builder().oid(UUID.randomUUID()).userOid(userOid).measurementTime(MEASUREMENT_TIME)
				.weight(new BigDecimal("72.50")).bmi(new BigDecimal("25.30")).version(3).createdBy("The Tester").build();

		HealthMetricDTO dto = mapper.toDto(entity);

		assertThat(dto.getOid()).isEqualTo(entity.getOid());
		assertThat(dto.getUserOid()).isEqualTo(userOid);
		assertThat(dto.getMeasurementTime()).isEqualTo(MEASUREMENT_TIME);
		assertThat(dto.getWeight()).isEqualByComparingTo("72.50");
		assertThat(dto.getBmi()).isEqualByComparingTo("25.30");
		assertThat(dto.getVersion()).isEqualTo(3);
	}

	@Test
	void shouldMapDtoToHealthMetric() {
		UUID userOid = UUID.randomUUID();
		HealthMetricDTO dto = HealthMetricDTO.builder().userOid(userOid).measurementTime(MEASUREMENT_TIME)
				.weight(new BigDecimal("72.50")).build();

		HealthMetric entity = mapper.toEntity(dto);

		assertThat(entity.getUserOid()).isEqualTo(userOid);
		assertThat(entity.getMeasurementTime()).isEqualTo(MEASUREMENT_TIME);
		assertThat(entity.getWeight()).isEqualByComparingTo("72.50");
		assertThat(entity.getBmi()).isNull();
		assertThat(entity.getCreated()).isNull();
		assertThat(entity.getCreatedBy()).isNull();
	}

	@Test
	void shouldReturnNullWhenHealthMetricIsNull() {
		assertThat(mapper.toDto(null)).isNull();
		assertThat(mapper.toEntity(null)).isNull();
	}

}
