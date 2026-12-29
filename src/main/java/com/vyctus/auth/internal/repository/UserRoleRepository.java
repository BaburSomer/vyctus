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

import com.vyctus.auth.internal.entity.UserRole;

public interface UserRoleRepository extends JpaRepository<UserRole, UUID> {

	@Query("SELECT ur FROM UserRole ur WHERE ur.user.oid = :userOid AND ur.role.oid = :roleOid")
	Optional<UserRole> findUserRole(UUID userOid, UUID roleOid);

	boolean existsByRoleOid(UUID roleOid);

	void deleteByUserOid(UUID userOid);

}
