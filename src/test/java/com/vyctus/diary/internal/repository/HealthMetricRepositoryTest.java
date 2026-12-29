/**
 * @Autor: 	 Babür Somer
 * @Date:	 21.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import com.vyctus.config.PostgresTestConfiguration;
import com.vyctus.diary.internal.entity.HealthMetric;

import jakarta.persistence.EntityManagerFactory;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestConfiguration.class)
class HealthMetricRepositoryTest {

	private static final Timestamp TIME_1 = Timestamp.valueOf(LocalDateTime.of(2026, 12, 19, 7, 30));
	private static final Timestamp TIME_2 = Timestamp.valueOf(LocalDateTime.of(2026, 12, 20, 7, 30));
	private static final Timestamp TIME_3 = Timestamp.valueOf(LocalDateTime.of(2026, 12, 21, 7, 30));

	@Autowired
	private HealthMetricRepository repo;

	@Autowired
	private EntityManagerFactory entityManagerFactory;

	private UUID user1;
	private UUID user2;

	@BeforeEach
	void setUp() {
		this.user1 = UUID.randomUUID();
		this.user2 = UUID.randomUUID();
	}

	@Test
	void shouldSaveAndFindHealthMetric() {
		UUID oid = repo.saveAndFlush(newMetric(user1, TIME_1, "72.50")).getOid();

		HealthMetric found = repo.findById(oid).orElseThrow();
		assertThat(found.getUserOid()).isEqualTo(user1);
		assertThat(found.getMeasurementTime()).isEqualTo(TIME_1);
		assertThat(found.getWeight()).isEqualByComparingTo("72.50");
		assertThat(found.getBmi()).isEqualByComparingTo("25.30");
	}

	@Test
	void shouldRetrieveHealthMetricsForUserOrderedByMeasurementTime() {
		repo.saveAndFlush(newMetric(user1, TIME_3, "72.00"));
		repo.saveAndFlush(newMetric(user1, TIME_1, "73.00"));
		repo.saveAndFlush(newMetric(user1, TIME_2, "72.50"));
		repo.saveAndFlush(newMetric(user2, TIME_2, "80.00"));

		List<HealthMetric> metrics = repo.retrieveHealthMetricsForUser(user1);

		assertThat(metrics).extracting(HealthMetric::getMeasurementTime).containsExactly(TIME_1, TIME_2, TIME_3);
		assertThat(metrics).extracting(HealthMetric::getUserOid).containsOnly(user1);
	}

	@Test
	void shouldReturnEmptyListWhenUserHasNoHealthMetrics() {
		repo.saveAndFlush(newMetric(user1, TIME_1, "72.50"));

		assertThat(repo.retrieveHealthMetricsForUser(user2)).isEmpty();
	}

	@Test
	void shouldAllowHealthMetricsOfDifferentUsersAtSameMeasurementTime() {
		repo.saveAndFlush(newMetric(user1, TIME_1, "72.50"));
		repo.saveAndFlush(newMetric(user2, TIME_1, "80.00"));

		assertThat(repo.retrieveHealthMetricsForUser(user2)).hasSize(1);
	}

	@Test
	void shouldRejectSecondHealthMetricOfSameUserAtSameMeasurementTime() {
		repo.saveAndFlush(newMetric(user1, TIME_1, "72.50"));

		assertThatThrownBy(() -> repo.saveAndFlush(newMetric(user1, TIME_1, "72.40")))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void shouldRetrieveClosestHealthMetricForUserWhenClosestIsBefore() {
		saveThreeMetricsOfUser1AndOneOfUser2();

		Optional<HealthMetric> closest = repo.retrieveClosestHealthMetricForUser(user1, at(2026, 12, 20, 10, 0));

		assertThat(closest).map(HealthMetric::getMeasurementTime).contains(TIME_2);
	}

	@Test
	void shouldRetrieveClosestHealthMetricForUserWhenClosestIsAfter() {
		saveThreeMetricsOfUser1AndOneOfUser2();

		Optional<HealthMetric> closest = repo.retrieveClosestHealthMetricForUser(user1, at(2026, 12, 21, 1, 0));

		assertThat(closest).map(HealthMetric::getMeasurementTime).contains(TIME_3);
	}

	@Test
	void shouldRetrieveClosestHealthMetricForUserWhenTimeMatchesExactly() {
		saveThreeMetricsOfUser1AndOneOfUser2();

		Optional<HealthMetric> closest = repo.retrieveClosestHealthMetricForUser(user1, TIME_1);

		assertThat(closest).map(HealthMetric::getMeasurementTime).contains(TIME_1);
	}

	@Test
	void shouldRetrieveClosestHealthMetricForUserOutsideTheMeasuredRange() {
		saveThreeMetricsOfUser1AndOneOfUser2();

		assertThat(repo.retrieveClosestHealthMetricForUser(user1, at(2026, 1, 1, 0, 0)))
				.map(HealthMetric::getMeasurementTime).contains(TIME_1);
		assertThat(repo.retrieveClosestHealthMetricForUser(user1, at(2027, 6, 1, 0, 0)))
				.map(HealthMetric::getMeasurementTime).contains(TIME_3);
	}

	@Test
	void shouldRetrieveEarlierHealthMetricWhenTwoAreEquallyClose() {
		saveThreeMetricsOfUser1AndOneOfUser2();

		Optional<HealthMetric> closest = repo.retrieveClosestHealthMetricForUser(user1, at(2026, 12, 20, 19, 30));

		assertThat(closest).map(HealthMetric::getMeasurementTime).contains(TIME_2);
	}

	@Test
	void shouldIgnoreHealthMetricsOfOtherUsersWhenRetrievingClosest() {
		repo.saveAndFlush(newMetric(user1, TIME_1, "72.50"));
		repo.saveAndFlush(newMetric(user2, TIME_2, "80.00"));

		Optional<HealthMetric> closest = repo.retrieveClosestHealthMetricForUser(user1, TIME_2);

		assertThat(closest).map(HealthMetric::getUserOid).contains(user1);
		assertThat(closest).map(HealthMetric::getMeasurementTime).contains(TIME_1);
	}

	@Test
	void shouldReturnEmptyWhenUserHasNoHealthMetricToBeClosest() {
		repo.saveAndFlush(newMetric(user1, TIME_1, "72.50"));

		assertThat(repo.retrieveClosestHealthMetricForUser(user2, TIME_1)).isEmpty();
	}

	@Test
	void shouldDeleteOnlyHealthMetricsOfGivenUser() {
		saveThreeMetricsOfUser1AndOneOfUser2();

		repo.deleteByUserOid(user1);
		repo.flush();

		assertThat(repo.retrieveHealthMetricsForUser(user1)).isEmpty();
		assertThat(repo.retrieveHealthMetricsForUser(user2)).hasSize(1);
	}

	@Test
	void shouldDeleteHealthMetricsOfUserWithOneStatement() {
		saveThreeMetricsOfUser1AndOneOfUser2();
		Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
		statistics.setStatisticsEnabled(true);
		statistics.clear();

		repo.deleteByUserOid(user1);
		repo.flush();

		assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
		statistics.setStatisticsEnabled(false);
	}

	private void saveThreeMetricsOfUser1AndOneOfUser2() {
		repo.saveAndFlush(newMetric(user1, TIME_1, "73.00"));
		repo.saveAndFlush(newMetric(user1, TIME_2, "72.50"));
		repo.saveAndFlush(newMetric(user1, TIME_3, "72.00"));
		repo.saveAndFlush(newMetric(user2, at(2026, 12, 20, 10, 0), "80.00"));
	}

	private static Timestamp at(int year, int month, int day, int hour, int minute) {
		return Timestamp.valueOf(LocalDateTime.of(year, month, day, hour, minute));
	}

	private HealthMetric newMetric(UUID userOid, Timestamp measurementTime, String weight) {
		return HealthMetric.builder().userOid(userOid).measurementTime(measurementTime).weight(new BigDecimal(weight))
				.bmi(new BigDecimal("25.30")).createdBy("The Tester").build();
	}

}
