/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.listener;

import static com.vyctus.common.logging.LogAssertions.assertOnlyLogged;
import static org.mockito.Mockito.verify;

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

		listener.onUserDeleted(new UserDeletedEvent(userOid));

		verify(mealRepo).deleteByUserOid(userOid);
		verify(healthMetricRepo).deleteByUserOid(userOid);
		assertOnlyLogged(output, UserDeletedListener.class, LogLevel.INFO,
				"Meals and health metrics of user " + userOid + " deleted");
	}
}
