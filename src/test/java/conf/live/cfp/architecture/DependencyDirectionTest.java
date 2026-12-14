package conf.live.cfp.architecture;

import static com.tngtech.archunit.core.domain.JavaClass.Predicates.simpleNameEndingWith;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import java.util.Arrays;
import java.util.stream.Stream;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.PackageMatcher;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/** Dependencies point inward, between domains only through ids, and never in a cycle. */
@AnalyzeClasses(packages = Layers.PRODUCTION_ROOT, importOptions = ImportOption.DoNotIncludeTests.class)
class DependencyDirectionTest {

	@ArchTest
	static final ArchRule domainIsIndependentOfOtherLayers = domainDependsOnNoOtherLayerRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule applicationIsIndependentOfAdaptersAndConfig = applicationDependsOnNoAdapterNorConfigRule(
			Layers.PRODUCTION);

	@ArchTest
	static final ArchRule inboundAdaptersIgnoreOutboundAdapters = inboundAdaptersDoNotDependOnOutboundRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule outboundAdaptersIgnoreInboundAdapters = outboundAdaptersDoNotDependOnInboundRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule adaptersIgnoreConfig = adaptersDependOnNoConfigRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule portsIgnoreUseCaseImplementations = portsDependOnNoUseCaseImplementationRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule domainsReferenceEachOtherOnlyById = domainsReferenceEachOtherOnlyByIdRule(Layers.PRODUCTION);

	@ArchTest
	static final ArchRule layersHaveNoCycles = layersHaveNoCyclesRule(Layers.PRODUCTION);

	static ArchRule domainDependsOnNoOtherLayerRule(Layers layers) {
		return noClasses().that().resideInAPackage(layers.domain()).should().dependOnClassesThat()
				.resideInAnyPackage(packages(layers.config(), layers.application(), layers.adapters()))
				.because("the domain is the center: it holds the business rules and must compile and be tested without "
						+ "any other layer");
	}

	static ArchRule applicationDependsOnNoAdapterNorConfigRule(Layers layers) {
		return noClasses().that().resideInAPackage(layers.application()).should().dependOnClassesThat()
				.resideInAnyPackage(packages(layers.config(), layers.adapters()))
				.because("the application must not know how it is called or stored: adapters and wiring depend on it, "
						+ "not the other way round");
	}

	static ArchRule inboundAdaptersDoNotDependOnOutboundRule(Layers layers) {
		return noClasses().that().resideInAPackage(layers.adaptersIn()).should().dependOnClassesThat()
				.resideInAPackage(layers.adaptersOut())
				.because("either adapter must be replaceable without touching the other: they talk through the application");
	}

	static ArchRule outboundAdaptersDoNotDependOnInboundRule(Layers layers) {
		return noClasses().that().resideInAPackage(layers.adaptersOut()).should().dependOnClassesThat()
				.resideInAPackage(layers.adaptersIn())
				.because("either adapter must be replaceable without touching the other: they talk through the application");
	}

	static ArchRule adaptersDependOnNoConfigRule(Layers layers) {
		return noClasses().that().resideInAPackage(layers.adapters()).should().dependOnClassesThat()
				.resideInAnyPackage(layers.config())
				.because("config is the composition root: it binds adapters to use cases, so nothing it wires may depend on it");
	}

	static ArchRule portsDependOnNoUseCaseImplementationRule(Layers layers) {
		return noClasses().that().resideInAnyPackage(layers.portIn(), layers.portOut()).should().dependOnClassesThat()
				.resideInAPackage(layers.useCases())
				.because("ports are the contracts the use case implementations and the adapters depend on, never the reverse");
	}

	/**
	 * A class of one domain may use a class of another domain only if it is an id value object: a class of that domain's
	 * {@code domain} package named {@code ...Id}. Shared packages (such as {@code conf.live.cfp.config}) belong to no
	 * domain and are not restricted here.
	 */
	static ArchRule domainsReferenceEachOtherOnlyByIdRule(Layers layers) {
		return classes().that(belongToADomain(layers)).should(referenceOtherDomainsOnlyById(layers))
				.because("domains do not share entities: a domain refers to another one by its id value objects only");
	}

	static ArchRule layersHaveNoCyclesRule(Layers layers) {
		return slices().matching(layers.domainAndLayer()).namingSlices("$1 $2").should().beFreeOfCycles()
				.because("a cycle between layers (of one domain or across domains) means one cannot be understood, tested or "
						+ "replaced without the other");
	}

	private static DescribedPredicate<JavaClass> belongToADomain(Layers layers) {
		return DescribedPredicate.describe("belong to a domain", javaClass -> layers.domainOf(javaClass).isPresent());
	}

	private static ArchCondition<JavaClass> referenceOtherDomainsOnlyById(Layers layers) {
		return new ArchCondition<>("reference other domains only through their id value objects") {
			@Override
			public void check(JavaClass origin, ConditionEvents events) {
				String domain = layers.domainOf(origin).orElseThrow();
				for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
					JavaClass target = dependency.getTargetClass();
					boolean otherDomain = layers.domainOf(target).filter(targetDomain -> !targetDomain.equals(domain)).isPresent();
					if (otherDomain && !isIdValueObject(target, layers)) {
						events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
					}
				}
			}
		};
	}

	private static boolean isIdValueObject(JavaClass target, Layers layers) {
		return PackageMatcher.of(layers.domain()).matches(target.getPackageName()) && simpleNameEndingWith("Id").test(target);
	}

	private static String[] packages(String[] first, String... more) {
		return Stream.concat(Arrays.stream(first), Arrays.stream(more)).toArray(String[]::new);
	}
}
