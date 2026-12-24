package com.vyctus.common.audit;

/**
 * An entity with the audit columns created_by and updated_by, filled by {@link AuditFieldsListener}.
 */
public interface Auditable {

	String getCreatedBy();

	void setCreatedBy(String createdBy);

	String getUpdatedBy();

	void setUpdatedBy(String updatedBy);
}
