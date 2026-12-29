package archfixture.r7.eclipsebad.api.service.impl;

import java.util.UUID;

import com.vyctus.common.version.VersionCheck;

/** Compiled by Eclipse: update checks the version in its lambda$0, patchByOid has a lambda$1 without the check. */
public class EclipseHalfCheckedServiceImpl {

	public Integer update(UUID oid, Integer version) {
		return version;
	}

	public Integer patchByOid(UUID oid, Integer version) {
		return version;
	}

	static void lambda$0(UUID oid, Integer version) {
		VersionCheck.requireCurrent(oid, version, 1);
	}

	static Integer lambda$1(Integer version) {
		return version;
	}
}
