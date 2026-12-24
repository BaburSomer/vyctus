package com.vyctus.common.audit;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.AuditorAware;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

/**
 * Fills createdBy on insert and updatedBy on update with the current auditor, when the field is empty.
 * An explicitly set value is kept (see docs/plans/54-audit-fields.md, decision A2).
 * Hibernate creates the listener through Spring, so the AuditorAware bean is injected.
 */
public class AuditFieldsListener {

	public static final String SYSTEM_AUDITOR = "system";

	private final ObjectProvider<AuditorAware<String>> auditorProvider;

	public AuditFieldsListener(ObjectProvider<AuditorAware<String>> auditorProvider) {
		this.auditorProvider = auditorProvider;
	}

	@PrePersist
	public void prePersist(Object entity) {
		if (entity instanceof Auditable auditable && isBlank(auditable.getCreatedBy())) {
			auditable.setCreatedBy(currentAuditor());
		}
	}

	@PreUpdate
	public void preUpdate(Object entity) {
		if (entity instanceof Auditable auditable && isBlank(auditable.getUpdatedBy())) {
			auditable.setUpdatedBy(currentAuditor());
		}
	}

	private String currentAuditor() {
		AuditorAware<String> auditorAware = auditorProvider.getIfAvailable();
		if (auditorAware == null) {
			return SYSTEM_AUDITOR;
		}
		return auditorAware.getCurrentAuditor().filter(auditor -> !isBlank(auditor)).orElse(SYSTEM_AUDITOR);
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}
}
