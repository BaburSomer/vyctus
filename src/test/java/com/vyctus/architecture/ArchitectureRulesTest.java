/**
 * @Autor: 	 Babür Somer
 * @Date:	 25.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.EvaluationResult;

/**
 * Proves that every rule of {@link ArchitectureRules} reports a deliberate violation and accepts a correct
 * example. The fixture classes live in the package archfixture of the test sources.
 */
class ArchitectureRulesTest {

	@Test
	void shouldAllowAccessToOwnInternalAndOtherModulesApi() {
		assertNoViolation(ArchitectureRules.moduleBoundaries("archfixture.r1.good"), "archfixture.r1.good");
	}

	@Test
	void shouldRejectAccessToOtherModulesInternal() {
		assertViolation(ArchitectureRules.moduleBoundaries("archfixture.r1.bad"), "archfixture.r1.bad", "BetaServiceImpl");
	}

	@Test
	void shouldAllowModulesToUseCommon() {
		assertNoViolation(ArchitectureRules.commonDependsOnNoModule("archfixture.r2.good"), "archfixture.r2.good");
	}

	@Test
	void shouldRejectCommonDependingOnModule() {
		assertViolation(ArchitectureRules.commonDependsOnNoModule("archfixture.r2.bad"), "archfixture.r2.bad", "Helper");
	}

	@Test
	void shouldAllowModulesWithoutCycles() {
		assertNoViolation(ArchitectureRules.modulesFreeOfCycles("archfixture.r2.good"), "archfixture.r2.good");
	}

	@Test
	void shouldRejectCycleBetweenModules() {
		assertViolation(ArchitectureRules.modulesFreeOfCycles("archfixture.r2.cycle"), "archfixture.r2.cycle", "BetaApi");
	}

	@Test
	void shouldAllowServicesExposingDtosOnly() {
		assertNoViolation(ArchitectureRules.SERVICES_EXPOSE_NO_INTERNAL_TYPES, "archfixture.r3.good");
	}

	@Test
	void shouldRejectServiceReturningEntity() {
		assertViolation(ArchitectureRules.SERVICES_EXPOSE_NO_INTERNAL_TYPES, "archfixture.r3.bad", "ReturnsEntityService");
	}

	@Test
	void shouldRejectServiceReturningEntityAsTypeArgument() {
		assertViolation(ArchitectureRules.SERVICES_EXPOSE_NO_INTERNAL_TYPES, "archfixture.r3.bad",
				"ReturnsWrappedEntityService");
	}

	@Test
	void shouldRejectServiceTakingEntities() {
		assertViolation(ArchitectureRules.SERVICES_EXPOSE_NO_INTERNAL_TYPES, "archfixture.r3.bad", "TakesEntitiesService");
	}

	@Test
	void shouldAllowCorrectlyPlacedClasses() {
		assertNoViolation(ArchitectureRules.ENTITIES_IN_ENTITY_PACKAGE, "archfixture.r4.good");
		assertNoViolation(ArchitectureRules.REPOSITORIES_IN_REPOSITORY_PACKAGE, "archfixture.r4.good");
		assertNoViolation(ArchitectureRules.MAPPERS_IN_MAPPER_PACKAGE, "archfixture.r4.good");
		assertNoViolation(ArchitectureRules.DTOS_IN_MODEL_PACKAGE, "archfixture.r4.good");
		assertNoViolation(ArchitectureRules.EXCEPTIONS_IN_EXCEPTION_PACKAGE, "archfixture.r4.good");
	}

	@Test
	void shouldRejectMisplacedEntityAndEmbeddable() {
		assertViolation(ArchitectureRules.ENTITIES_IN_ENTITY_PACKAGE, "archfixture.r4.bad", "BadEntity");
		assertViolation(ArchitectureRules.ENTITIES_IN_ENTITY_PACKAGE, "archfixture.r4.bad", "BadId");
	}

	@Test
	void shouldRejectMisplacedRepository() {
		assertViolation(ArchitectureRules.REPOSITORIES_IN_REPOSITORY_PACKAGE, "archfixture.r4.bad", "BadRepository");
	}

	@Test
	void shouldRejectMisplacedMapper() {
		assertViolation(ArchitectureRules.MAPPERS_IN_MAPPER_PACKAGE, "archfixture.r4.bad", "BadMapper");
	}

	@Test
	void shouldRejectMisplacedDto() {
		assertViolation(ArchitectureRules.DTOS_IN_MODEL_PACKAGE, "archfixture.r4.bad", "BadDTO");
	}

	@Test
	void shouldRejectMisplacedException() {
		assertViolation(ArchitectureRules.EXCEPTIONS_IN_EXCEPTION_PACKAGE, "archfixture.r4.bad", "BadException");
	}

	@Test
	void shouldAllowEventInEventPackage() {
		assertNoViolation(ArchitectureRules.EVENTS_IN_EVENT_PACKAGE, "archfixture.r4.good");
	}

	@Test
	void shouldRejectMisplacedEvent() {
		assertViolation(ArchitectureRules.EVENTS_IN_EVENT_PACKAGE, "archfixture.r4.bad", "BadEvent");
	}

	@Test
	void shouldAllowTransactionalServiceImplementations() {
		assertNoViolation(ArchitectureRules.SERVICE_IMPLS_ARE_TRANSACTIONAL_SERVICES, "archfixture.r5.good");
	}

	@Test
	void shouldRejectServiceImplementationWithoutServiceAnnotation() {
		assertViolation(ArchitectureRules.SERVICE_IMPLS_ARE_TRANSACTIONAL_SERVICES, "archfixture.r5.bad",
				"NoServiceAnnotationImpl");
	}

	@Test
	void shouldRejectServiceImplementationWithoutTransactional() {
		assertViolation(ArchitectureRules.SERVICE_IMPLS_ARE_TRANSACTIONAL_SERVICES, "archfixture.r5.bad",
				"NoTransactionalImpl");
	}

	@Test
	void shouldAllowMapperWithSpringComponentModel() {
		assertNoViolation(ArchitectureRules.MAPPERS_USE_SPRING_COMPONENT_MODEL, "archfixture.r5.good");
	}

	@Test
	void shouldRejectMapperWithoutSpringComponentModel() {
		assertViolation(ArchitectureRules.MAPPERS_USE_SPRING_COMPONENT_MODEL, "archfixture.r5.bad", "DefaultModelMapper");
	}

	@Test
	void shouldAllowNamedRepositoryMethodsWithQuery() {
		assertNoViolation(ArchitectureRules.NAMED_REPOSITORY_METHODS_HAVE_QUERY, "archfixture.r6.good");
	}

	@Test
	void shouldRejectNamedRepositoryMethodWithoutQuery() {
		assertViolation(ArchitectureRules.NAMED_REPOSITORY_METHODS_HAVE_QUERY, "archfixture.r6.bad",
				"retrieveThingsForOwner");
	}

	@Test
	void shouldAllowServiceChangesWithVersionCheck() {
		assertNoViolation(ArchitectureRules.SERVICE_CHANGES_CHECK_VERSION, "archfixture.r7.good");
	}

	@Test
	void shouldAllowVersionCheckInLambdaOfEclipseCompiler() {
		assertNoViolation(ArchitectureRules.SERVICE_CHANGES_CHECK_VERSION, "archfixture.r7.eclipse");
	}

	@Test
	void shouldRejectMissingVersionCheckInOneOfTwoLambdasOfEclipseCompiler() {
		assertViolation(ArchitectureRules.SERVICE_CHANGES_CHECK_VERSION, "archfixture.r7.eclipsebad",
				"EclipseHalfCheckedServiceImpl.patchByOid(");
	}

	@Test
	void shouldRejectServiceChangesWithoutVersionCheck() {
		assertViolation(ArchitectureRules.SERVICE_CHANGES_CHECK_VERSION, "archfixture.r7.bad", "UncheckedServiceImpl.update(");
		assertViolation(ArchitectureRules.SERVICE_CHANGES_CHECK_VERSION, "archfixture.r7.bad",
				"UncheckedServiceImpl.patchByOid(");
	}

	@Test
	void shouldAllowListenerInListenerPackageAndSameTransaction() {
		assertNoViolation(ArchitectureRules.LISTENERS_IN_LISTENER_PACKAGE, "archfixture.r8.good");
		assertNoViolation(ArchitectureRules.LISTENERS_RUN_IN_SAME_TRANSACTION, "archfixture.r8.good");
	}

	@Test
	void shouldRejectMisplacedListener() {
		assertViolation(ArchitectureRules.LISTENERS_IN_LISTENER_PACKAGE, "archfixture.r8.bad", "MisplacedListener");
	}

	@Test
	void shouldRejectListenerOutsideTheTransaction() {
		assertViolation(ArchitectureRules.LISTENERS_RUN_IN_SAME_TRANSACTION, "archfixture.r8.bad", "AfterCommitListener");
		assertViolation(ArchitectureRules.LISTENERS_RUN_IN_SAME_TRANSACTION, "archfixture.r8.bad", "AsyncListener");
		assertViolation(ArchitectureRules.LISTENERS_RUN_IN_SAME_TRANSACTION, "archfixture.r8.bad", "AsyncClassListener");
	}

	@Test
	void shouldAllowDtoWithEquals() {
		assertNoViolation(ArchitectureRules.DTOS_COMPARE_BY_VALUE, "archfixture.r9.good");
	}

	@Test
	void shouldRejectDtoWithoutEquals() {
		assertViolation(ArchitectureRules.DTOS_COMPARE_BY_VALUE, "archfixture.r9.bad", "IdentityDTO");
	}

	@Test
	void shouldAllowSlf4jLogger() {
		assertNoViolation(ArchitectureRules.LOGGERS_ARE_UNIFORM, "archfixture.r10.good");
		assertNoViolation(ArchitectureRules.NO_STANDARD_STREAMS, "archfixture.r10.good");
		assertNoViolation(ArchitectureRules.NO_JAVA_UTIL_LOGGING, "archfixture.r10.good");
	}

	@Test
	void shouldRejectLoggerFieldWithOtherNameOrModifiers() {
		assertViolation(ArchitectureRules.LOGGERS_ARE_UNIFORM, "archfixture.r10.bad", "OtherNameLogger");
		assertViolation(ArchitectureRules.LOGGERS_ARE_UNIFORM, "archfixture.r10.bad", "PublicLogger");
		assertViolation(ArchitectureRules.LOGGERS_ARE_UNIFORM, "archfixture.r10.bad", "InstanceLogger");
	}

	@Test
	void shouldRejectStandardStreamsAndStackTracePrints() {
		assertViolation(ArchitectureRules.NO_STANDARD_STREAMS, "archfixture.r10.bad", "StreamPrinter.out(");
		assertViolation(ArchitectureRules.NO_STANDARD_STREAMS, "archfixture.r10.bad", "StreamPrinter.err(");
		assertViolation(ArchitectureRules.NO_STANDARD_STREAMS, "archfixture.r10.bad", "StreamPrinter.stackTrace(");
	}

	@Test
	void shouldRejectJavaUtilLogging() {
		assertViolation(ArchitectureRules.NO_JAVA_UTIL_LOGGING, "archfixture.r10.bad", "JavaUtilLogger");
	}

	private static EvaluationResult evaluate(ArchRule rule, String fixturePackage) {
		JavaClasses classes = new ClassFileImporter().importPackages(fixturePackage);
		return rule.evaluate(classes);
	}

	private static void assertNoViolation(ArchRule rule, String fixturePackage) {
		EvaluationResult result = evaluate(rule, fixturePackage);
		assertThat(result.hasViolation()).as(result.getFailureReport().toString()).isFalse();
	}

	private static void assertViolation(ArchRule rule, String fixturePackage, String expectedInReport) {
		EvaluationResult result = evaluate(rule, fixturePackage);
		assertThat(result.hasViolation()).isTrue();
		assertThat(result.getFailureReport().getDetails()).anyMatch(detail -> detail.contains(expectedInReport));
	}

}
