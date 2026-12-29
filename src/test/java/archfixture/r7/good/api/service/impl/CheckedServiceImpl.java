package archfixture.r7.good.api.service.impl;

import java.util.Optional;
import java.util.UUID;

import com.vyctus.common.version.VersionCheck;

public class CheckedServiceImpl {

	public Optional<Integer> update(UUID oid, Integer version) {
		return Optional.of(1).map(current -> {
			VersionCheck.requireCurrent(oid, version, current);
			return current;
		});
	}

	public Integer patchByOid(UUID oid, Integer version) {
		VersionCheck.requireCurrent(oid, version, 1);
		return version;
	}

	public Integer insert(Integer version) {
		return version;
	}
}
