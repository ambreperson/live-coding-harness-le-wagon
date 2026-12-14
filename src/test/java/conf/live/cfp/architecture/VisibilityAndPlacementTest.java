package conf.live.cfp.architecture;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;

import org.springframework.context.annotation.Configuration;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

/** Only ports, domain types and the use case implementations are public; wiring stays in {@code config}. */
@AnalyzeClasses(packages = Layers.PRODUCTION_ROOT, importOptions = ImportOption.DoNotIncludeTests.class)
class VisibilityAndPlacementTest {

	@ArchTest
	static final ArchRule adaptersArePackagePrivate = adaptersAreNotPublicRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule configurationClassesArePackagePrivate = configurationClassesAreNotPublicRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule springConfigurationIsInConfig = springConfigurationLivesInConfigRule(Layers.PRODUCTION);

	/** Covers controllers, DTOs, JPA entities, Spring Data repositories, persistence adapters and exception handlers. */
	static ArchRule adaptersAreNotPublicRule(Layers layers) {
		return classes().that().resideInAPackage(layers.adapters()).and().areTopLevelClasses().should().notBePublic()
				.because("only ports, domain types and the use case implementations (which config instantiates from another "
						+ "package) are public: the rest of the code reaches an adapter through a port, never directly");
	}

	static ArchRule configurationClassesAreNotPublicRule(Layers layers) {
		return classes().that().resideInAnyPackage(layers.config()).and().areTopLevelClasses().should().notBePublic()
				.because("only ports, domain types and the use case implementations are public: nothing calls a "
						+ "configuration class, Spring does");
	}

	/** The {@code @SpringBootApplication} class is not concerned: it carries a meta-annotation, not {@code @Configuration}. */
	static ArchRule springConfigurationLivesInConfigRule(Layers layers) {
		return classes().that().areAnnotatedWith(Configuration.class).should().resideInAnyPackage(layers.config())
				.because("config is the composition root: all wiring sits in one known place per domain, where a missing "
						+ "binding is easy to find");
	}
}
