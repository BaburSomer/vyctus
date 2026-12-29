package archfixture.r7.eclipse.api.service.impl;

import java.util.UUID;

import com.vyctus.common.version.VersionCheck;

/**
 * What the Eclipse compiler makes of a version check in a lambda: a method lambda$0 whose name does not tell that it
 * belongs to update. Written by hand, so that the case is also tested with javac.
 */
public class EclipseLambdaServiceImpl {

	public Integer update(UUID oid, Integer version) {
		return version;
	}

	static void lambda$0(UUID oid, Integer version) {
		VersionCheck.requireCurrent(oid, version, 1);
	}
}
