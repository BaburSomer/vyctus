/**
 * @Autor: 	 Babür Somer
 * @Date:	 25.November 2026
 * @Version: 1.0
 *
 */
package com.vyctus.auth.internal.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.auth.internal.entity.User;

public interface UserRepository extends JpaRepository<User, UUID> {

	/** Without regard to case, with the expression of the unique index of V33. */
	@Query(nativeQuery = true, value = """
			SELECT oid FROM auth.users
			WHERE lower(username COLLATE "und-x-icu") = lower(CAST(:username AS varchar) COLLATE "und-x-icu")
			""")
	Optional<UUID> retrieveOidForUsername(String username);

	/** Without regard to case, with the expression of the unique index of V33. */
	@Query(nativeQuery = true, value = """
			SELECT oid FROM auth.users
			WHERE lower(email COLLATE "und-x-icu") = lower(CAST(:email AS varchar) COLLATE "und-x-icu")
			""")
	Optional<UUID> retrieveOidForEmail(String email);

}
