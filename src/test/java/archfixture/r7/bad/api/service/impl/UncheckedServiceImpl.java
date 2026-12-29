package archfixture.r7.bad.api.service.impl;

import java.util.UUID;

public class UncheckedServiceImpl {

	public Integer update(UUID oid, Integer version) {
		return version;
	}

	public Integer patchByOid(UUID oid, Integer version) {
		return version;
	}
}
