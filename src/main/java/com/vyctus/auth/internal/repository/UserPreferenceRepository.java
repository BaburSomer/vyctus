/**
 * @Autor: 	 Babür Somer
 * @Date:	 27.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.internal.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.auth.internal.entity.UserPreference;

public interface UserPreferenceRepository extends JpaRepository<UserPreference, UUID> {

	@Query("SELECT up FROM UserPreference up WHERE up.user.oid = :userOid")
	List<UserPreference> retrieveUserPreferencesForUser(UUID userOid);

	void deleteByUserOid(UUID userOid);
}
