/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.version;

import java.util.UUID;

import com.vyctus.common.api.exception.StaleVersionException;

/**
 * Optimistic locking for the api services: a change is accepted only from a DTO with the current version (#70).
 */
public final class VersionCheck {

	private VersionCheck() {
	}

	/** Throws a StaleVersionException when the given version is missing or is not the current one. */
	public static void requireCurrent(UUID oid, Integer givenVersion, Integer currentVersion) {
		if (givenVersion == null || !givenVersion.equals(currentVersion)) {
			throw new StaleVersionException(oid, givenVersion, currentVersion);
		}
	}
}
