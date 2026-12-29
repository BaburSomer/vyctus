/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.api.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vyctus.auth.api.model.UserDTO;
import com.vyctus.auth.api.service.UserService;
import com.vyctus.common.validation.ValueRange;
import com.vyctus.common.version.VersionCheck;
import com.vyctus.diary.api.exception.UnknownUserException;
import com.vyctus.diary.api.model.HealthMetricDTO;
import com.vyctus.diary.api.service.HealthMetricService;
import com.vyctus.diary.internal.entity.HealthMetric;
import com.vyctus.diary.internal.mapper.HealthMetricMapper;
import com.vyctus.diary.internal.repository.HealthMetricRepository;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@Transactional
public class HealthMetricServiceImpl implements HealthMetricService {

	private static final ValueRange WEIGHT = ValueRange.between("0.01", "1000", "kg");

	/** Also rejects a height that was entered in metres. */
	private static final ValueRange HEIGHT = ValueRange.between("50", "300", "cm");

	private final HealthMetricRepository repo;
	private final HealthMetricMapper     mapper;
	private final UserService            userService;

	public HealthMetricServiceImpl(HealthMetricRepository repo, HealthMetricMapper mapper, UserService userService) {
		super();
		this.repo        = repo;
		this.mapper      = mapper;
		this.userService = userService;
	}

	@Override
	public Optional<HealthMetricDTO> findHealthMetricByOid(UUID oid) {
		return repo.findById(oid).map(mapper::toDto);
	}

	@Override
	public List<HealthMetricDTO> retrieveHealthMetricsForUser(UUID userOid) {
		return repo.retrieveHealthMetricsForUser(userOid).stream().map(mapper::toDto).toList();
	}

	@Override
	public Optional<HealthMetricDTO> retrieveClosestHealthMetricForUser(UUID userOid, Timestamp time) {
		return repo.retrieveClosestHealthMetricForUser(userOid, time).map(mapper::toDto);
	}

	@Override
	public HealthMetricDTO insert(HealthMetricDTO dto) {
		UserDTO user = findUser(dto.getUserOid());
		BigDecimal bmi = calculateBmi(dto.getWeight(), user.getHeight());

		HealthMetric entity = mapper.toEntity(dto);
		// An insert always creates a new row: the database identity of the DTO is ignored.
		entity.setOid(null);
		entity.setVersion(null);
		entity.setBmi(bmi);

		HealthMetric saved = repo.save(entity);
		repo.flush(); // a constraint error must come before the log line
		log.info("Health metric {} inserted", saved.getOid());
		return mapper.toDto(saved);
	}

	@Override
	public Optional<HealthMetricDTO> update(UUID oid, HealthMetricDTO dto) {
		return repo.findById(oid).map(metric -> {
			VersionCheck.requireCurrent(oid, dto.getVersion(), metric.getVersion());
			UserDTO user = findUser(metric.getUserOid());
			BigDecimal bmi = calculateBmi(dto.getWeight(), user.getHeight());

			metric.setMeasurementTime(dto.getMeasurementTime());
			metric.setWeight(dto.getWeight());
			metric.setBmi(bmi);

			HealthMetric updated = repo.save(metric);
			repo.flush(); // raises the version before it is mapped
			log.info("Health metric {} updated", oid);

			return mapper.toDto(updated);
		});
	}

	@Override
	public Boolean deleteByOid(UUID oid) {
		if (!repo.existsById(oid)) {
			return false;
		}

		repo.deleteById(oid);
		repo.flush(); // a constraint error must come before the log line
		log.info("Health metric {} deleted", oid);
		return true;
	}

	private UserDTO findUser(UUID userOid) {
		return Optional.ofNullable(userOid).flatMap(userService::findUserByOid)
				.orElseThrow(() -> new UnknownUserException(userOid));
	}

	/**
	 * BMI = weight (kg) / (height (m))^2, height is stored in cm. Throws an InvalidValueException when weight or height
	 * is missing or out of range.
	 */
	private static BigDecimal calculateBmi(BigDecimal weight, BigDecimal heightInCm) {
		WEIGHT.require("weight", weight);
		HEIGHT.require("height of the user", heightInCm);
		BigDecimal heightInM = heightInCm.movePointLeft(2);
		return weight.divide(heightInM.multiply(heightInM), 2, RoundingMode.HALF_UP);
	}
}
