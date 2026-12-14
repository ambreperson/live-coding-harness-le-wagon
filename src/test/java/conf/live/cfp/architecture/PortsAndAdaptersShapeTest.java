package conf.live.cfp.architecture;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.INTERFACES;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.RECORDS;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;

import jakarta.persistence.Entity;

/** What each package holds: ports are contracts, use cases sit in {@code application}, framework types stay in adapters. */
@AnalyzeClasses(packages = Layers.PRODUCTION_ROOT, importOptions = ImportOption.DoNotIncludeTests.class)
class PortsAndAdaptersShapeTest {

	@ArchTest
	static final ArchRule outboundPortsAreInterfaces = outboundPortsHoldOnlyInterfacesRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule inboundPortsAreInterfacesAndCommands = inboundPortsHoldOnlyInterfacesAndCommandsRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule useCaseImplementationsAreInApplication = useCaseImplementationsLiveInApplicationRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule applicationHoldsOnlyUseCaseImplementations = applicationHoldsOnlyUseCaseImplementationsRule(
			Layers.PRODUCTION);

	@ArchTest
	static final ArchRule outboundPortsAreImplementedByOutboundAdapters = outboundPortImplementationsLiveInOutboundAdaptersRule(
			Layers.PRODUCTION);

	@ArchTest
	static final ArchRule controllersAreInTheWebAdapter = controllersLiveInWebAdapterRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule controllersCallInboundPortsOnly = controllersDependOnInboundPortsOnlyRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule entitiesAreInThePersistenceAdapter = entitiesLiveInPersistenceAdapterRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule controllerAdvicesAreInTheWebAdapter = controllerAdvicesLiveInWebAdapterRule(Layers.PRODUCTION);

	static ArchRule outboundPortsHoldOnlyInterfacesRule(Layers layers) {
		return classes().that().resideInAPackage(layers.portOut()).should().beInterfaces()
				.because("a port is a contract: its implementation is an adapter, so a class here is a misplaced adapter");
	}

	/** A command is a record named {@code ...Command}, built from domain value objects, that carries the input of a use case. */
	static ArchRule inboundPortsHoldOnlyInterfacesAndCommandsRule(Layers layers) {
		return classes().that().resideInAPackage(layers.portIn()).should(ArchCondition
				.from(INTERFACES.or(RECORDS.and(simpleNameEndingWith("Command"))).as("be interfaces or command records")))
				.because("a port is a contract: it holds the use case interfaces and the commands they take, and nothing "
						+ "that could carry behavior");
	}

	static ArchRule useCaseImplementationsLiveInApplicationRule(Layers layers) {
		return classes().that().implement(resideInAPackage(layers.portIn())).should().resideInAPackage(layers.useCases())
				.because("the orchestration of a use case is the application's job: an adapter only translates and calls "
						+ "the use case interface");
	}

	static ArchRule applicationHoldsOnlyUseCaseImplementationsRule(Layers layers) {
		return classes().that().resideInAPackage(layers.useCases()).and().areTopLevelClasses().should()
				.implement(resideInAPackage(layers.portIn()))
				.because("the application layer holds use case implementations, one per class; a helper is a sign that a "
						+ "rule belongs in the domain or that two jobs share a class");
	}

	static ArchRule outboundPortImplementationsLiveInOutboundAdaptersRule(Layers layers) {
		return classes().that().implement(resideInAPackage(layers.portOut())).should().resideInAPackage(layers.adaptersOut())
				.because("what the application needs from the outside (storage, other systems) is provided by an outbound "
						+ "adapter, which is the only place allowed to know how");
	}

	static ArchRule controllersLiveInWebAdapterRule(Layers layers) {
		return classes().that().areMetaAnnotatedWith(Controller.class).should().resideInAPackage(layers.web())
				.because("a controller is the HTTP edge of the application: it belongs to the inbound web adapter");
	}

	static ArchRule controllersDependOnInboundPortsOnlyRule(Layers layers) {
		return noClasses().that().areMetaAnnotatedWith(Controller.class).should().dependOnClassesThat()
				.resideInAnyPackage(layers.portOut(), layers.adaptersOut(), layers.useCases(), "org.springframework.data..",
						"jakarta.persistence..")
				.because("a controller calls the use case interface (a port.in), never a repository, an entity or the "
						+ "implementation, so that the web can be tested with a mocked use case and replaced");
	}

	static ArchRule entitiesLiveInPersistenceAdapterRule(Layers layers) {
		return classes().that().areAnnotatedWith(Entity.class).should().resideInAPackage(layers.persistence())
				.because("the JPA model is a storage detail, separate from the domain aggregate and mapped by hand");
	}

	static ArchRule controllerAdvicesLiveInWebAdapterRule(Layers layers) {
		return classes().that().areMetaAnnotatedWith(ControllerAdvice.class).should().resideInAPackage(layers.web())
				.because("mapping exceptions to HTTP responses is the web adapter's job; domain and application never "
						+ "throw HTTP exceptions");
	}
}
