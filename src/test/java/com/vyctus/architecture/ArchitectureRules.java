/**
 * @Autor: 	 Babür Somer
 * @Date:	 25.December 2026
 * @Version: 1.0
 *
 */
package com.vyctus.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.fields;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.util.stream.Stream;

import org.mapstruct.Mapper;
import org.slf4j.Logger;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaAnnotation;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.domain.JavaModifier;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.GeneralCodingRules;
import com.vyctus.common.version.VersionCheck;

import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;

/**
 * The architecture rules of CLAUDE.md as ArchUnit rules (#47). ArchitectureTest applies them to the production
 * classes, ArchitectureRulesTest proves each of them against fixtures.
 * <p>
 * A module is the first package below the root package (e.g. com.vyctus.diary); {@value #COMMON} is shared code
 * that belongs to no module.
 */
final class ArchitectureRules {

	static final String COMMON = "common";

	private ArchitectureRules() {
	}

	// R1 module boundaries ----------------------------------------------------------------------------------------

	/** A module uses another module only through its api packages, never through its internal packages. */
	static ArchRule moduleBoundaries(String root) {
		return classes().that().resideInAPackage(root + "..")
				.should(new ArchCondition<JavaClass>("access other modules only through their api packages") {
					@Override
					public void check(JavaClass origin, ConditionEvents events) {
						String originModule = module(root, origin);
						origin.getDirectDependenciesFromSelf().forEach(dependency -> {
							JavaClass target = dependency.getTargetClass();
							String targetModule = module(root, target);
							boolean otherModule = targetModule != null && !targetModule.equals(originModule);
							if (otherModule && target.getPackageName().startsWith(root + "." + targetModule + ".internal")) {
								events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
							}
						});
					}
				});
	}

	// R2 common and cycles ----------------------------------------------------------------------------------------

	/** Shared code in common depends on no module. */
	static ArchRule commonDependsOnNoModule(String root) {
		return classes().that().resideInAPackage(root + "." + COMMON + "..")
				.should(new ArchCondition<JavaClass>("depend on no module") {
					@Override
					public void check(JavaClass origin, ConditionEvents events) {
						origin.getDirectDependenciesFromSelf().forEach(dependency -> {
							String targetModule = module(root, dependency.getTargetClass());
							if (targetModule != null && !targetModule.equals(COMMON)) {
								events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
							}
						});
					}
				});
	}

	/** No cycle between modules. */
	static ArchRule modulesFreeOfCycles(String root) {
		return slices().matching(root + ".(*)..").should().beFreeOfCycles();
	}

	// R3 DTOs only ------------------------------------------------------------------------------------------------

	/** Public methods of api services take and return no internal type, generic type arguments included. */
	static final ArchRule SERVICES_EXPOSE_NO_INTERNAL_TYPES = methods().that().arePublic()
			.and().areDeclaredInClassesThat().resideInAPackage("..api.service..")
			.should(new ArchCondition<JavaMethod>("take and return no type of an internal package") {
				@Override
				public void check(JavaMethod method, ConditionEvents events) {
					Stream.concat(Stream.of(method.getReturnType()), method.getParameterTypes().stream())
							.flatMap(type -> type.getAllInvolvedRawTypes().stream())
							.filter(type -> type.getPackageName().contains(".internal"))
							.distinct()
							.forEach(type -> events.add(SimpleConditionEvent.violated(method,
									method.getFullName() + " exposes " + type.getName())));
				}
			});

	// R4 placement ------------------------------------------------------------------------------------------------

	static final ArchRule ENTITIES_IN_ENTITY_PACKAGE = classes().that().areAnnotatedWith(Entity.class)
			.or().areAnnotatedWith(Embeddable.class)
			.should().resideInAPackage("..internal.entity..");

	static final ArchRule REPOSITORIES_IN_REPOSITORY_PACKAGE = classes().that().areInterfaces()
			.and().areAssignableTo(Repository.class)
			.should().resideInAPackage("..internal.repository..");

	static final ArchRule MAPPERS_IN_MAPPER_PACKAGE = classes().that().areAnnotatedWith(Mapper.class)
			.should().resideInAPackage("..internal.mapper..");

	static final ArchRule DTOS_IN_MODEL_PACKAGE = classes().that().haveSimpleNameEndingWith("DTO")
			.should().resideInAPackage("..api.model..");

	static final ArchRule EXCEPTIONS_IN_EXCEPTION_PACKAGE = classes().that().areAssignableTo(Exception.class)
			.should().resideInAPackage("..api.exception..");

	static final ArchRule EVENTS_IN_EVENT_PACKAGE = classes().that().haveSimpleNameEndingWith("Event")
			.should().resideInAPackage("..api.event..");

	// R5 Spring wiring --------------------------------------------------------------------------------------------

	static final ArchRule SERVICE_IMPLS_ARE_TRANSACTIONAL_SERVICES = classes().that()
			.resideInAPackage("..api.service.impl..").and().areTopLevelClasses()
			.and().doNotHaveModifier(JavaModifier.ABSTRACT)
			.should().beAnnotatedWith(Service.class)
			.andShould().beAnnotatedWith(Transactional.class);

	static final ArchRule MAPPERS_USE_SPRING_COMPONENT_MODEL = classes().that().areAnnotatedWith(Mapper.class)
			.should().beAnnotatedWith(new DescribedPredicate<JavaAnnotation<?>>("@Mapper(componentModel = \"spring\")") {
				@Override
				public boolean test(JavaAnnotation<?> annotation) {
					return annotation.getRawType().isEquivalentTo(Mapper.class)
							&& annotation.get("componentModel").map("spring"::equals).orElse(false);
				}
			});

	// R8 listeners ------------------------------------------------------------------------------------------------

	static final ArchRule LISTENERS_IN_LISTENER_PACKAGE = methods().that().areMetaAnnotatedWith(EventListener.class)
			.or().areAnnotatedWith(EventListener.class)
			.should().beDeclaredInClassesThat().resideInAPackage("..internal.listener..");

	/** A listener deletes its data in the transaction of the publisher, so that an error keeps everything. */
	static final ArchRule LISTENERS_RUN_IN_SAME_TRANSACTION = methods().that().areMetaAnnotatedWith(EventListener.class)
			.or().areAnnotatedWith(EventListener.class)
			.should().notBeAnnotatedWith(TransactionalEventListener.class)
			.andShould().notBeAnnotatedWith(Async.class)
			.andShould().beDeclaredInClassesThat().areNotAnnotatedWith(Async.class);

	// R6 service method naming in repositories --------------------------------------------------------------------

	/** Spring Data cannot derive a query from list..., find... or retrieve... names of CLAUDE.md. */
	static final ArchRule NAMED_REPOSITORY_METHODS_HAVE_QUERY = methods().that()
			.areDeclaredInClassesThat().areAssignableTo(Repository.class)
			.and().haveNameMatching("(list|find|retrieve).*")
			.should().beAnnotatedWith(Query.class);

	// R7 optimistic locking ---------------------------------------------------------------------------------------

	/**
	 * javac names a lambda after its method (lambda$update$0), so ArchUnit counts its calls for that method. The Eclipse
	 * compiler names it lambda$0: there the rule counts the lambdas of the class that check the version. Maven and CI use
	 * javac.
	 */
	private static final String ECLIPSE_LAMBDA = "lambda\\$\\d+";

	private static final String SERVICE_CHANGES = "update|patchByOid";

	/** Every update and patchByOid of a service implementation checks the version of the DTO. */
	static final ArchRule SERVICE_CHANGES_CHECK_VERSION = methods().that().arePublic()
			.and().areDeclaredInClassesThat().resideInAPackage("..api.service.impl..")
			.and().haveNameMatching(SERVICE_CHANGES)
			.should(new ArchCondition<JavaMethod>("call VersionCheck.requireCurrent") {
				@Override
				public void check(JavaMethod method, ConditionEvents events) {
					if (!checksVersion(method) && !eclipseLambdasCheckVersion(method.getOwner())) {
						events.add(SimpleConditionEvent.violated(method,
								method.getFullName() + " does not call VersionCheck.requireCurrent"));
					}
				}
			});

	// R9 DTO equality ---------------------------------------------------------------------------------------------

	/** Lombok's @Data leaves no trace in the bytecode, but its equals does. */
	static final ArchRule DTOS_COMPARE_BY_VALUE = classes().that().haveSimpleNameEndingWith("DTO")
			.should(new ArchCondition<JavaClass>("declare equals (Lombok @Data)") {
				@Override
				public void check(JavaClass dto, ConditionEvents events) {
					if (dto.tryGetMethod("equals", Object.class).isEmpty()) {
						events.add(SimpleConditionEvent.violated(dto, dto.getName() + " does not declare equals"));
					}
				}
			});

	// R10 logging -------------------------------------------------------------------------------------------------

	/** What Lombok's @Slf4j generates; the annotation itself leaves no trace in the bytecode. */
	static final ArchRule LOGGERS_ARE_UNIFORM = fields().that().haveRawType(Logger.class)
			.should().bePrivate().andShould().beStatic().andShould().beFinal().andShould().haveName("log");

	/** System.out, System.err and printStackTrace. */
	static final ArchRule NO_STANDARD_STREAMS = GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS;

	static final ArchRule NO_JAVA_UTIL_LOGGING = GeneralCodingRules.NO_CLASSES_SHOULD_USE_JAVA_UTIL_LOGGING;

	// -------------------------------------------------------------------------------------------------------------

	private static boolean checksVersion(JavaMethod method) {
		return method.getMethodCallsFromSelf().stream()
				.anyMatch(call -> call.getTargetOwner().isEquivalentTo(VersionCheck.class)
						&& call.getName().equals("requireCurrent"));
	}

	/** As many Eclipse lambdas check the version as there are public update and patchByOid methods without a direct call. */
	private static boolean eclipseLambdasCheckVersion(JavaClass service) {
		long unchecked = service.getMethods().stream()
				.filter(method -> method.getModifiers().contains(JavaModifier.PUBLIC))
				.filter(method -> method.getName().matches(SERVICE_CHANGES))
				.filter(method -> !checksVersion(method)).count();
		long checkingLambdas = service.getMethods().stream()
				.filter(method -> method.getName().matches(ECLIPSE_LAMBDA))
				.filter(ArchitectureRules::checksVersion).count();
		return checkingLambdas >= unchecked;
	}

	/** The module of a class below the root package, or null for a class outside the modules. */
	private static String module(String root, JavaClass javaClass) {
		String packageName = javaClass.getPackageName();
		if (!packageName.startsWith(root + ".")) {
			return null;
		}
		String rest = packageName.substring(root.length() + 1);
		int dot = rest.indexOf('.');
		return dot < 0 ? rest : rest.substring(0, dot);
	}
}
