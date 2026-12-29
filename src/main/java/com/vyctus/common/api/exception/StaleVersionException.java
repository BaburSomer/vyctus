/**
 * @Autor: 	 Babür Somer
 * @Date:	 29.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.api.exception;

import java.util.UUID;

import org.springframework.dao.OptimisticLockingFailureException;

/**
 * Thrown when an update or patch carries no version or an outdated one: the row was changed since the caller read it.
 * Two transactions at the same moment end in a sibling of this exception at the flush, so callers catch
 * {@link OptimisticLockingFailureException} for both cases.
 */
public class StaleVersionException extends OptimisticLockingFailureException {

	private static final long serialVersionUID = 1L;

	private final UUID    oid;
	private final Integer givenVersion;
	private final Integer currentVersion;

	public StaleVersionException(UUID oid, Integer givenVersion, Integer currentVersion) {
		super(message(oid, givenVersion, currentVersion));
		this.oid            = oid;
		this.givenVersion   = givenVersion;
		this.currentVersion = currentVersion;
	}

	public UUID getOid() {
		return oid;
	}

	/** The version of the DTO, null when it had none. */
	public Integer getGivenVersion() {
		return givenVersion;
	}

	public Integer getCurrentVersion() {
		return currentVersion;
	}

	private static String message(UUID oid, Integer givenVersion, Integer currentVersion) {
		if (givenVersion == null) {
			return "Missing version for " + oid + ": current " + currentVersion;
		}
		return "Outdated version for " + oid + ": given " + givenVersion + ", current " + currentVersion;
	}
}
