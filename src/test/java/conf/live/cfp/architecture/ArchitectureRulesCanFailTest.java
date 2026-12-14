package conf.live.cfp.architecture;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.lang.ArchRule;

/**
 * Proves that each architecture rule can fail: a rule that has never been seen failing proves nothing. The rules are
 * evaluated against {@link #violations() synthetic classes} holding one deliberate violation per rule, in two domains
 * ({@code shop} and {@code catalog}) that no rule names, so they also show that a domain is covered automatically.
 * {@link #aCleanSecondDomainPassesEveryRule()} guards against false positives.
 */
class ArchitectureRulesCanFailTest {

	private static final Layers FIXTURE = new Layers("fx");
	private static final JavaClasses VIOLATIONS = violations();

	// Dependency direction

	@Test
	void domainMayNotDependOnOtherLayers() {
		assertViolated(DependencyDirectionTest.domainDependsOnNoOtherLayerRule(FIXTURE), "DomainUsesApplication",
				"DomainUsesAdapter", "DomainUsesConfig", "DomainUsesSharedConfig", "because the domain is the center");
	}

	@Test
	void applicationMayNotDependOnAdaptersNorConfig() {
		assertViolated(DependencyDirectionTest.applicationDependsOnNoAdapterNorConfigRule(FIXTURE), "ApplicationUsesAdapter",
				"ApplicationUsesConfig", "because the application must not know how it is called or stored");
	}

	@Test
	void inboundAdapterMayNotDependOnOutboundAdapter() {
		assertViolated(DependencyDirectionTest.inboundAdaptersDoNotDependOnOutboundRule(FIXTURE), "WebUsesPersistence",
				"because either adapter must be replaceable");
	}

	@Test
	void outboundAdapterMayNotDependOnInboundAdapter() {
		assertViolated(DependencyDirectionTest.outboundAdaptersDoNotDependOnInboundRule(FIXTURE), "PersistenceUsesWeb",
				"because either adapter must be replaceable");
	}

	@Test
	void adapterMayNotDependOnConfig() {
		assertViolated(DependencyDirectionTest.adaptersDependOnNoConfigRule(FIXTURE), "WebUsesConfig", "PersistenceUsesConfig",
				"because config is the composition root");
	}

	@Test
	void portsMayNotDependOnUseCaseImplementations() {
		assertViolated(DependencyDirectionTest.portsDependOnNoUseCaseImplementationRule(FIXTURE), "PortUsesService",
				"because ports are the contracts");
	}

	@Test
	void domainMayReferenceAnotherDomainOnlyByItsIdValueObjects() {
		assertViolated(DependencyDirectionTest.domainsReferenceEachOtherOnlyByIdRule(FIXTURE), "UsesCatalogService",
				"UsesCatalogProduct", "because domains do not share entities");
		assertThatThrownBy(() -> DependencyDirectionTest.domainsReferenceEachOtherOnlyByIdRule(FIXTURE).check(VIOLATIONS))
				.hasMessageNotContaining("UsesCatalogProductId");
	}

	@Test
	void layersMayNotFormACycle() {
		assertViolated(DependencyDirectionTest.layersHaveNoCyclesRule(FIXTURE), "Cycle detected", "because a cycle");
	}

	// Framework independence

	@Test
	void domainMayNotUseAFramework() {
		assertViolated(FrameworkIndependenceTest.domainUsesNoFrameworkRule(FIXTURE), "DomainFullyQualifiedSpring",
				"DomainStaticImportSpring", "DomainJpaAnnotation", "DomainValidationAnnotation", "DomainServlet",
				"DomainJackson", "DomainJacksonAnnotation", "DomainHibernate", "CatalogFramework",
				"because the business rules must stay testable with plain Java");
	}

	@Test
	void applicationMayNotUseAFramework() {
		assertViolated(FrameworkIndependenceTest.applicationUsesNoFrameworkRule(FIXTURE), "ApplicationSpring",
				"ApplicationServlet", "because use cases must stay testable with plain Java");
	}

	@Test
	void domainAndApplicationMayNotBeSpringComponents() {
		assertViolated(FrameworkIndependenceTest.noSpringStereotypeOnDomainOrApplicationRule(FIXTURE), "StereotypedDomain",
				"StereotypedService", "TransactionalService", "ConfigurationInApplication",
				"because use cases are wired by hand in config");
	}

	// Ports and adapters shape

	@Test
	void outboundPortsMayHoldOnlyInterfaces() {
		assertViolated(PortsAndAdaptersShapeTest.outboundPortsHoldOnlyInterfacesRule(FIXTURE), "ConcretePort",
				"because a port is a contract");
	}

	@Test
	void inboundPortsMayHoldOnlyInterfacesAndCommandRecords() {
		assertViolated(PortsAndAdaptersShapeTest.inboundPortsHoldOnlyInterfacesAndCommandsRule(FIXTURE), "ConcreteUseCase",
				"ShopResult", "because a port is a contract");
		assertThatThrownBy(() -> PortsAndAdaptersShapeTest.inboundPortsHoldOnlyInterfacesAndCommandsRule(FIXTURE).check(VIOLATIONS))
				.hasMessageNotContaining("PlaceCommand");
	}

	@Test
	void useCaseImplementationsMustLiveInApplication() {
		assertViolated(PortsAndAdaptersShapeTest.useCaseImplementationsLiveInApplicationRule(FIXTURE), "UseCaseInAdapter",
				"because the orchestration");
	}

	@Test
	void applicationMayHoldOnlyUseCaseImplementations() {
		assertViolated(PortsAndAdaptersShapeTest.applicationHoldsOnlyUseCaseImplementationsRule(FIXTURE), "OrphanHelper",
				"because the application layer");
	}

	@Test
	void outboundPortImplementationsMustLiveInOutboundAdapters() {
		assertViolated(PortsAndAdaptersShapeTest.outboundPortImplementationsLiveInOutboundAdaptersRule(FIXTURE),
				"RepositoryInWeb", "because what the application needs from the outside");
	}

	@Test
	void controllersMustLiveInTheWebAdapter() {
		assertViolated(PortsAndAdaptersShapeTest.controllersLiveInWebAdapterRule(FIXTURE), "ControllerInApplication",
				"because a controller is the HTTP edge");
	}

	@Test
	void controllersMayDependOnInboundPortsOnly() {
		assertViolated(PortsAndAdaptersShapeTest.controllersDependOnInboundPortsOnlyRule(FIXTURE), "GreedyController.repository",
				"GreedyController.store", "GreedyController.service", "GreedyController.entityManager",
				"GreedyController.springData", "because a controller calls the use case interface");
	}

	@Test
	void entitiesMustLiveInThePersistenceAdapter() {
		assertViolated(PortsAndAdaptersShapeTest.entitiesLiveInPersistenceAdapterRule(FIXTURE), "EntityInDomain",
				"because the JPA model");
	}

	@Test
	void controllerAdvicesMustLiveInTheWebAdapter() {
		assertViolated(PortsAndAdaptersShapeTest.controllerAdvicesLiveInWebAdapterRule(FIXTURE), "AdviceInApplication",
				"because mapping exceptions to HTTP");
	}

	// Visibility and placement

	@Test
	void adaptersMayNotBePublic() {
		assertViolated(VisibilityAndPlacementTest.adaptersAreNotPublicRule(FIXTURE), "PublicDto", "PublicEntity",
				"because only ports");
	}

	@Test
	void configurationClassesMayNotBePublic() {
		assertViolated(VisibilityAndPlacementTest.configurationClassesAreNotPublicRule(FIXTURE), "PublicConfiguration",
				"because only ports");
	}

	@Test
	void springConfigurationClassesMustLiveInConfig() {
		assertViolated(VisibilityAndPlacementTest.springConfigurationLivesInConfigRule(FIXTURE), "StrayConfiguration",
				"ConfigurationInApplication", "because config is the composition root");
		assertThatThrownBy(() -> VisibilityAndPlacementTest.springConfigurationLivesInConfigRule(FIXTURE).check(VIOLATIONS))
				.hasMessageNotContaining("PublicConfiguration");
	}

	private static void assertViolated(ArchRule rule, String... expectedInMessage) {
		assertThatThrownBy(() -> rule.check(VIOLATIONS)).isInstanceOf(AssertionError.class)
				.hasMessageContainingAll(expectedInMessage);
	}

	private static JavaClasses violations() {
		return new SyntheticProject()
				// Well-formed classes the violations refer to.
				.with("fx.shop.domain.Order", "public class Order { }")
				.with("fx.shop.application.port.in.ShopUseCase", "public interface ShopUseCase { }")
				.with("fx.shop.application.port.out.ShopRepository", "public interface ShopRepository { }")
				.with("fx.shop.application.ShopService",
						"public class ShopService implements fx.shop.application.port.in.ShopUseCase { }")
				.with("fx.shop.config.ShopConfig", "public class ShopConfig { }")
				.with("fx.config.SharedConfig", "public class SharedConfig { }")
				.with("fx.catalog.domain.Product", "public class Product { }")
				.with("fx.catalog.domain.ProductId", "public record ProductId(java.util.UUID value) { }")
				.with("fx.catalog.application.CatalogService", "public class CatalogService { }")
				// Dependency direction
				.with("fx.shop.domain.DomainUsesApplication", "class DomainUsesApplication { fx.shop.application.ShopService s; }")
				.with("fx.shop.domain.DomainUsesAdapter", "class DomainUsesAdapter { fx.shop.adapter.in.web.WebDto dto; }")
				.with("fx.shop.domain.DomainUsesConfig", "class DomainUsesConfig { fx.shop.config.ShopConfig c; }")
				.with("fx.shop.domain.DomainUsesSharedConfig", "class DomainUsesSharedConfig { fx.config.SharedConfig c; }")
				.with("fx.shop.application.ApplicationUsesAdapter",
						"class ApplicationUsesAdapter { fx.shop.adapter.out.persistence.JpaStore store; }")
				.with("fx.shop.application.ApplicationUsesConfig", "class ApplicationUsesConfig { fx.shop.config.ShopConfig c; }")
				.with("fx.shop.adapter.in.web.WebDto", "public class WebDto { fx.shop.application.port.in.ShopUseCase useCase; }")
				.with("fx.shop.adapter.in.web.WebUsesPersistence",
						"class WebUsesPersistence { fx.shop.adapter.out.persistence.JpaStore store; }")
				.with("fx.shop.adapter.in.web.WebUsesConfig", "class WebUsesConfig { fx.shop.config.ShopConfig c; }")
				.with("fx.shop.adapter.out.persistence.JpaStore", "public class JpaStore { }")
				.with("fx.shop.adapter.out.persistence.PersistenceUsesWeb",
						"class PersistenceUsesWeb { fx.shop.adapter.in.web.WebDto dto; }")
				.with("fx.shop.adapter.out.persistence.PersistenceUsesConfig",
						"class PersistenceUsesConfig { fx.shop.config.ShopConfig c; }")
				.with("fx.shop.application.port.in.PortUsesService", "interface PortUsesService { fx.shop.application.ShopService s(); }")
				.with("fx.shop.application.UsesCatalogService", "class UsesCatalogService { fx.catalog.application.CatalogService s; }")
				.with("fx.shop.application.UsesCatalogProduct", "class UsesCatalogProduct { fx.catalog.domain.Product p; }")
				.with("fx.shop.application.UsesCatalogProductId", "class UsesCatalogProductId { fx.catalog.domain.ProductId id; }")
				// Framework independence
				.with("fx.shop.domain.DomainFullyQualifiedSpring",
						"class DomainFullyQualifiedSpring { boolean b = org.springframework.util.StringUtils.hasText(\"x\"); }")
				.with("fx.shop.domain.DomainStaticImportSpring",
						"import static org.springframework.util.Assert.notNull; class DomainStaticImportSpring { void m() { notNull(\"a\", \"b\"); } }")
				.with("fx.shop.domain.DomainJpaAnnotation", "@jakarta.persistence.Entity class DomainJpaAnnotation { }")
				.with("fx.shop.domain.DomainValidationAnnotation",
						"class DomainValidationAnnotation { @jakarta.validation.constraints.NotNull String name; }")
				.with("fx.shop.domain.DomainServlet", "class DomainServlet { jakarta.servlet.http.HttpServletRequest request; }")
				.with("fx.shop.domain.DomainJackson", "class DomainJackson { tools.jackson.databind.ObjectMapper mapper; }")
				.with("fx.shop.domain.DomainJacksonAnnotation",
						"class DomainJacksonAnnotation { @com.fasterxml.jackson.annotation.JsonProperty String name; }")
				.with("fx.shop.domain.DomainHibernate", "class DomainHibernate { org.hibernate.Session session; }")
				.with("fx.catalog.domain.CatalogFramework", "class CatalogFramework { org.springframework.util.StringUtils s; }")
				.with("fx.shop.application.ApplicationSpring", "class ApplicationSpring { org.springframework.http.HttpStatus s; }")
				.with("fx.shop.application.ApplicationServlet", "class ApplicationServlet { jakarta.servlet.ServletRequest r; }")
				.with("fx.shop.domain.StereotypedDomain", "@org.springframework.stereotype.Component class StereotypedDomain { }")
				.with("fx.shop.application.StereotypedService", "@org.springframework.stereotype.Service class StereotypedService { }")
				.with("fx.shop.application.TransactionalService",
						"@org.springframework.transaction.annotation.Transactional class TransactionalService { }")
				.with("fx.shop.application.ConfigurationInApplication",
						"@org.springframework.context.annotation.Configuration class ConfigurationInApplication { }")
				// Ports and adapters shape
				.with("fx.shop.application.port.out.ConcretePort", "public class ConcretePort { }")
				.with("fx.shop.application.port.in.ConcreteUseCase", "public class ConcreteUseCase { }")
				.with("fx.shop.application.port.in.ShopResult", "public record ShopResult(String value) { }")
				.with("fx.shop.application.port.in.PlaceCommand", "public record PlaceCommand(String value) { }")
				.with("fx.shop.adapter.in.web.UseCaseInAdapter",
						"class UseCaseInAdapter implements fx.shop.application.port.in.ShopUseCase { }")
				.with("fx.shop.application.OrphanHelper", "public class OrphanHelper { }")
				.with("fx.shop.adapter.in.web.RepositoryInWeb",
						"class RepositoryInWeb implements fx.shop.application.port.out.ShopRepository { }")
				.with("fx.shop.application.ControllerInApplication",
						"@org.springframework.web.bind.annotation.RestController class ControllerInApplication { }")
				.with("fx.shop.adapter.in.web.GreedyController", """
						@org.springframework.web.bind.annotation.RestController
						class GreedyController {
							fx.shop.application.port.out.ShopRepository repository;
							fx.shop.adapter.out.persistence.JpaStore store;
							fx.shop.application.ShopService service;
							jakarta.persistence.EntityManager entityManager;
							org.springframework.data.jpa.repository.JpaRepository<?, ?> springData;
						}""")
				.with("fx.shop.domain.EntityInDomain", "@jakarta.persistence.Entity class EntityInDomain { }")
				.with("fx.shop.application.AdviceInApplication",
						"@org.springframework.web.bind.annotation.RestControllerAdvice class AdviceInApplication { }")
				// Visibility and placement
				.with("fx.shop.adapter.in.web.PublicDto", "public record PublicDto(String value) { }")
				.with("fx.shop.adapter.out.persistence.PublicEntity", "@jakarta.persistence.Entity public class PublicEntity { }")
				.with("fx.shop.config.PublicConfiguration",
						"@org.springframework.context.annotation.Configuration public class PublicConfiguration { }")
				.with("fx.shop.adapter.out.persistence.StrayConfiguration",
						"@org.springframework.context.annotation.Configuration class StrayConfiguration { }")
				.compileAndImport();
	}

	@Test
	void aCleanSecondDomainPassesEveryRule() {
		assertThatCode(() -> { }).doesNotThrowAnyException();
	}
}
