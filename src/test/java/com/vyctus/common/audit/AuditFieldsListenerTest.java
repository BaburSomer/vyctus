/**
 * @Autor: 	 Babür Somer
 * @Date:	 24.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.common.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.domain.AuditorAware;

@ExtendWith(MockitoExtension.class)
class AuditFieldsListenerTest {

	@Mock
	private ObjectProvider<AuditorAware<String>> auditorProvider;

	@Mock
	private AuditorAware<String> auditorAware;

	@Test
	void shouldSetCreatedByToCurrentAuditorWhenNull() {
		givenAuditor("alice");
		AuditedThing thing = new AuditedThing();

		new AuditFieldsListener(auditorProvider).prePersist(thing);

		assertThat(thing.getCreatedBy()).isEqualTo("alice");
	}

	@Test
	void shouldSetCreatedByToCurrentAuditorWhenBlank() {
		givenAuditor("alice");
		AuditedThing thing = new AuditedThing();
		thing.setCreatedBy("  ");

		new AuditFieldsListener(auditorProvider).prePersist(thing);

		assertThat(thing.getCreatedBy()).isEqualTo("alice");
	}

	@Test
	void shouldKeepExplicitCreatedBy() {
		AuditedThing thing = new AuditedThing();
		thing.setCreatedBy("The Tester");

		new AuditFieldsListener(auditorProvider).prePersist(thing);

		assertThat(thing.getCreatedBy()).isEqualTo("The Tester");
	}

	@Test
	void shouldNotTouchUpdatedByOnPersist() {
		givenAuditor("alice");
		AuditedThing thing = new AuditedThing();

		new AuditFieldsListener(auditorProvider).prePersist(thing);

		assertThat(thing.getUpdatedBy()).isNull();
	}

	@Test
	void shouldSetUpdatedByToCurrentAuditorWhenNull() {
		givenAuditor("bob");
		AuditedThing thing = new AuditedThing();
		thing.setCreatedBy("alice");

		new AuditFieldsListener(auditorProvider).preUpdate(thing);

		assertThat(thing.getUpdatedBy()).isEqualTo("bob");
		assertThat(thing.getCreatedBy()).isEqualTo("alice");
	}

	@Test
	void shouldKeepExplicitUpdatedBy() {
		AuditedThing thing = new AuditedThing();
		thing.setUpdatedBy("Another Tester");

		new AuditFieldsListener(auditorProvider).preUpdate(thing);

		assertThat(thing.getUpdatedBy()).isEqualTo("Another Tester");
	}

	@Test
	void shouldFallBackToSystemWhenNoAuditorAwareBeanExists() {
		when(auditorProvider.getIfAvailable()).thenReturn(null);
		AuditedThing thing = new AuditedThing();

		new AuditFieldsListener(auditorProvider).prePersist(thing);

		assertThat(thing.getCreatedBy()).isEqualTo(AuditFieldsListener.SYSTEM_AUDITOR);
	}

	@Test
	void shouldFallBackToSystemWhenAuditorAwareReturnsNoAuditor() {
		when(auditorProvider.getIfAvailable()).thenReturn(auditorAware);
		when(auditorAware.getCurrentAuditor()).thenReturn(Optional.empty());
		AuditedThing thing = new AuditedThing();

		new AuditFieldsListener(auditorProvider).prePersist(thing);

		assertThat(thing.getCreatedBy()).isEqualTo("system");
	}

	@Test
	void shouldIgnoreEntitiesThatAreNotAuditable() {
		Object notAuditable = new Object();

		new AuditFieldsListener(auditorProvider).prePersist(notAuditable);
		new AuditFieldsListener(auditorProvider).preUpdate(notAuditable);
	}

	@Test
	void shouldProvideSystemAsCurrentAuditor() {
		assertThat(new SystemAuditorAware().getCurrentAuditor()).contains("system");
	}

	private void givenAuditor(String auditor) {
		when(auditorProvider.getIfAvailable()).thenReturn(auditorAware);
		when(auditorAware.getCurrentAuditor()).thenReturn(Optional.of(auditor));
	}

	private static class AuditedThing implements Auditable {

		private String createdBy;
		private String updatedBy;

		@Override
		public String getCreatedBy() {
			return createdBy;
		}

		@Override
		public void setCreatedBy(String createdBy) {
			this.createdBy = createdBy;
		}

		@Override
		public String getUpdatedBy() {
			return updatedBy;
		}

		@Override
		public void setUpdatedBy(String updatedBy) {
			this.updatedBy = updatedBy;
		}
	}

}
