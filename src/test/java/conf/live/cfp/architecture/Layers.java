package conf.live.cfp.architecture;

import java.util.Optional;

import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.PackageMatcher;

/**
 * Package patterns of the hexagon, generic over the domain: {@code <root>.<domain>.<layer>}. The domain name is a wildcard,
 * so a domain added later is covered without editing any rule. A root other than the production one is only used to
 * evaluate the rules against synthetic classes.
 */
record Layers(String root) {

	static final String PRODUCTION_ROOT = "conf.live.cfp";
	static final Layers PRODUCTION = new Layers(PRODUCTION_ROOT);

	String domain() {
		return root + ".*.domain..";
	}

	/** The application layer with its ports. */
	String application() {
		return root + ".*.application..";
	}

	/** Only the package holding the use case implementations, not the ports below it. */
	String useCases() {
		return root + ".*.application";
	}

	String portIn() {
		return root + ".*.application.port.in..";
	}

	String portOut() {
		return root + ".*.application.port.out..";
	}

	String adapters() {
		return root + ".*.adapter..";
	}

	String adaptersIn() {
		return root + ".*.adapter.in..";
	}

	String adaptersOut() {
		return root + ".*.adapter.out..";
	}

	String web() {
		return root + ".*.adapter.in.web..";
	}

	String persistence() {
		return root + ".*.adapter.out.persistence..";
	}

	/** The per-domain configuration packages and the shared one. */
	String[] config() {
		return new String[] { root + ".*.config..", root + ".config.." };
	}

	/** Matches a class of a domain, and captures the domain name and the layer. */
	String domainAndLayer() {
		return root + ".(*).(*)..";
	}

	/** The domain a class belongs to, empty for shared or foreign classes (the shared config package, the JDK...). */
	Optional<String> domainOf(JavaClass javaClass) {
		return PackageMatcher.of(domainAndLayer()).match(javaClass.getPackageName()).map(result -> result.getGroup(1));
	}
}
