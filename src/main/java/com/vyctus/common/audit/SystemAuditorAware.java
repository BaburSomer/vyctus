package com.vyctus.common.audit;

import java.util.Optional;

import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;

/**
 * Current auditor until there is authentication: always "system".
 */
@Component
public class SystemAuditorAware implements AuditorAware<String> {

	@Override
	public Optional<String> getCurrentAuditor() {
		return Optional.of(AuditFieldsListener.SYSTEM_AUDITOR);
	}
}
