package conf.live.cfp.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/**
 * The domain and the application know no framework. ArchUnit reads bytecode, so a framework type is caught whether it is
 * imported, written fully qualified, imported statically or only used as an annotation.
 */
@AnalyzeClasses(packages = Layers.PRODUCTION_ROOT, importOptions = ImportOption.DoNotIncludeTests.class)
class FrameworkIndependenceTest {

	/** Spring, Jakarta (persistence, validation, servlet...), Jackson 2 and 3, and Hibernate. */
	private static final String[] FRAMEWORKS = { "org.springframework..", "jakarta..", "tools.jackson..",
			"com.fasterxml.jackson..", "org.hibernate.." };

	@ArchTest
	static final ArchRule domainUsesNoFramework = domainUsesNoFrameworkRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule applicationUsesNoFramework = applicationUsesNoFrameworkRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule domainAndApplicationAreNotSpringComponents = noSpringStereotypeOnDomainOrApplicationRule(
			Layers.PRODUCTION);

	static ArchRule domainUsesNoFrameworkRule(Layers layers) {
		return noClasses().that().resideInAPackage(layers.domain()).should().dependOnClassesThat()
				.resideInAnyPackage(FRAMEWORKS)
				.because("the business rules must stay testable with plain Java and survive a change of framework or "
						+ "transport: frameworks live in adapters and config");
	}

	static ArchRule applicationUsesNoFrameworkRule(Layers layers) {
		return noClasses().that().resideInAPackage(layers.application()).should().dependOnClassesThat()
				.resideInAnyPackage(FRAMEWORKS)
				.because("use cases must stay testable with plain Java: frameworks live in adapters and config");
	}

	/**
	 * Redundant with the two rules above for the annotation types themselves, but it states the reason of the most likely
	 * mistake: annotating a use case to get it injected.
	 */
	static ArchRule noSpringStereotypeOnDomainOrApplicationRule(Layers layers) {
		return noClasses().that().resideInAnyPackage(layers.domain(), layers.application()).should()
				.beMetaAnnotatedWith(Component.class).orShould().beAnnotatedWith(Transactional.class)
				.because("use cases are wired by hand in config (a @Bean method), not by annotating them: @Service, "
						+ "@Component, @Repository, @Configuration and @Transactional belong to adapters and config");
	}
}
