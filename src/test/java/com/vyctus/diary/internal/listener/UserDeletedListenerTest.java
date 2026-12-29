/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.listener;

import static com.vyctus.common.logging.LogAssertions.assertNothingLogged;
import static com.vyctus.common.logging.LogAssertions.assertOnlyLogged;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import com.vyctus.auth.api.event.UserDeletedEvent;
import com.vyctus.diary.internal.repository.HealthMetricRepository;
import com.vyctus.diary.internal.repository.MealRepository;

@ExtendWith(MockitoExtension.class)
class UserDeletedListenerTest {

	@Mock
	private MealRepository mealRepo;

	@Mock
	private HealthMetricRepository healthMetricRepo;

	@InjectMocks
	private UserDeletedListener listener;

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldDeleteAndLogDiaryDataOfDeletedUser(CapturedOutput output) {
		UUID userOid = UUID.randomUUID();
		when(mealRepo.deleteByUserOid(userOid)).thenReturn(3);
		when(healthMetricRepo.deleteByUserOid(userOid)).thenReturn(0);

		listener.onUserDeleted(new UserDeletedEvent(userOid));

		assertOnlyLogged(output, UserDeletedListener.class, LogLevel.INFO,
				"3 meals and 0 health metrics of user " + userOid + " deleted");
	}

	@Test
	@ExtendWith(OutputCaptureExtension.class)
	void shouldNotLogWhenDeletedUserHasNoDiaryData(CapturedOutput output) {
		UUID userOid = UUID.randomUUID();
		when(mealRepo.deleteByUserOid(userOid)).thenReturn(0);
		when(healthMetricRepo.deleteByUserOid(userOid)).thenReturn(0);

		listener.onUserDeleted(new UserDeletedEvent(userOid));

		verify(healthMetricRepo).deleteByUserOid(userOid);
		assertNothingLogged(output, UserDeletedListener.class);
	}
}
