/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.diary.internal.listener;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.vyctus.auth.api.event.UserDeletedEvent;
import com.vyctus.diary.internal.repository.HealthMetricRepository;
import com.vyctus.diary.internal.repository.MealRepository;

import lombok.extern.slf4j.Slf4j;

/**
 * Deletes the diary data of a deleted user, in the transaction that deletes the user.
 */
@Slf4j
@Component
public class UserDeletedListener {

	private final MealRepository         mealRepo;
	private final HealthMetricRepository healthMetricRepo;

	public UserDeletedListener(MealRepository mealRepo, HealthMetricRepository healthMetricRepo) {
		super();
		this.mealRepo         = mealRepo;
		this.healthMetricRepo = healthMetricRepo;
	}

	@EventListener
	public void onUserDeleted(UserDeletedEvent event) {
		mealRepo.deleteByUserOid(event.userOid());
		healthMetricRepo.deleteByUserOid(event.userOid());
		log.info("Meals and health metrics of user {} deleted", event.userOid());
	}
}
