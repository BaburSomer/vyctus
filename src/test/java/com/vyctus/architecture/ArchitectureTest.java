/**
 * @Autor: 	 Babür Somer
 * @Date:	 25.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.architecture;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Applies the architecture rules of CLAUDE.md to the production classes (#47).
 */
@AnalyzeClasses(packages = ArchitectureTest.ROOT, importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	static final String ROOT = "com.vyctus";

	@ArchTest
	static final ArchRule modulesAccessOtherModulesOnlyThroughTheirApi = ArchitectureRules.moduleBoundaries(ROOT);

	@ArchTest
	static final ArchRule commonDependsOnNoModule = ArchitectureRules.commonDependsOnNoModule(ROOT);

	@ArchTest
	static final ArchRule modulesAreFreeOfCycles = ArchitectureRules.modulesFreeOfCycles(ROOT);

	@ArchTest
	static final ArchRule servicesExposeNoInternalTypes = ArchitectureRules.SERVICES_EXPOSE_NO_INTERNAL_TYPES;

	@ArchTest
	static final ArchRule entitiesResideInEntityPackage = ArchitectureRules.ENTITIES_IN_ENTITY_PACKAGE;

	@ArchTest
	static final ArchRule repositoriesResideInRepositoryPackage = ArchitectureRules.REPOSITORIES_IN_REPOSITORY_PACKAGE;

	@ArchTest
	static final ArchRule mappersResideInMapperPackage = ArchitectureRules.MAPPERS_IN_MAPPER_PACKAGE;

	@ArchTest
	static final ArchRule dtosResideInModelPackage = ArchitectureRules.DTOS_IN_MODEL_PACKAGE;

	@ArchTest
	static final ArchRule dtosCompareByValue = ArchitectureRules.DTOS_COMPARE_BY_VALUE;

	@ArchTest
	static final ArchRule exceptionsResideInExceptionPackage = ArchitectureRules.EXCEPTIONS_IN_EXCEPTION_PACKAGE;

	@ArchTest
	static final ArchRule eventsResideInEventPackage = ArchitectureRules.EVENTS_IN_EVENT_PACKAGE;

	@ArchTest
	static final ArchRule serviceImplementationsAreTransactionalServices = ArchitectureRules.SERVICE_IMPLS_ARE_TRANSACTIONAL_SERVICES;

	@ArchTest
	static final ArchRule mappersUseSpringComponentModel = ArchitectureRules.MAPPERS_USE_SPRING_COMPONENT_MODEL;

	@ArchTest
	static final ArchRule namedRepositoryMethodsHaveQuery = ArchitectureRules.NAMED_REPOSITORY_METHODS_HAVE_QUERY;

	@ArchTest
	static final ArchRule serviceChangesCheckVersion = ArchitectureRules.SERVICE_CHANGES_CHECK_VERSION;

	@ArchTest
	static final ArchRule listenersResideInListenerPackage = ArchitectureRules.LISTENERS_IN_LISTENER_PACKAGE;

	@ArchTest
	static final ArchRule listenersRunInSameTransaction = ArchitectureRules.LISTENERS_RUN_IN_SAME_TRANSACTION;

	@ArchTest
	static final ArchRule loggersAreUniform = ArchitectureRules.LOGGERS_ARE_UNIFORM;

	@ArchTest
	static final ArchRule noStandardStreams = ArchitectureRules.NO_STANDARD_STREAMS;

	@ArchTest
	static final ArchRule noJavaUtilLogging = ArchitectureRules.NO_JAVA_UTIL_LOGGING;

}
