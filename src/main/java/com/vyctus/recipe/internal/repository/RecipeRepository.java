/**
 * @Autor: 	 Babür Somer
 * @Date:	 30.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.recipe.internal.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.vyctus.recipe.internal.entity.Recipe;

public interface RecipeRepository extends JpaRepository<Recipe, UUID> {

	@Query("SELECT r FROM Recipe r WHERE r.enabled = true ORDER BY r.name")
	List<Recipe> listEnabledRecipes();

	@Query("SELECT r.oid FROM Recipe r WHERE r.name = :name")
	Optional<UUID> retrieveOidForName(String name);

	/** true when the recipe in the database has another version or no longer exists. */
	@Query("SELECT COUNT(r) = 0 FROM Recipe r WHERE r.oid = :oid AND r.version = :version")
	boolean isOutdated(UUID oid, Integer version);
}
