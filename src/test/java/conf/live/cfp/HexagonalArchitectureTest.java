package conf.live.cfp;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/** Guards the dependency rule of the hexagon: dependencies point inwards only. */
class HexagonalArchitectureTest {

	private static final Path PROPOSAL = Path.of("src/main/java/conf/live/cfp/proposal");
	private static final List<String> FRAMEWORKS = List.of("import org.springframework", "import jakarta", "import tools.jackson",
			"import com.fasterxml");

	@Test
	void domainDependsOnNoFrameworkNorOnOuterLayers() throws IOException {
		assertThat(violations(PROPOSAL.resolve("domain"), concat(FRAMEWORKS, "import conf.live.cfp.proposal.application",
				"import conf.live.cfp.proposal.adapter", "import conf.live.cfp.proposal.config"))).isEmpty();
	}

	@Test
	void applicationDependsOnNoFrameworkNorOnAdapters() throws IOException {
		assertThat(violations(PROPOSAL.resolve("application"),
				concat(FRAMEWORKS, "import conf.live.cfp.proposal.adapter", "import conf.live.cfp.proposal.config"))).isEmpty();
	}

	@Test
	void inboundAndOutboundAdaptersDoNotDependOnEachOther() throws IOException {
		assertThat(violations(PROPOSAL.resolve("adapter/in"), List.of("import conf.live.cfp.proposal.adapter.out"))).isEmpty();
		assertThat(violations(PROPOSAL.resolve("adapter/out"), List.of("import conf.live.cfp.proposal.adapter.in"))).isEmpty();
	}

	private static List<String> concat(List<String> base, String... more) {
		return Stream.concat(base.stream(), Stream.of(more)).toList();
	}

	private static List<String> violations(Path root, List<String> forbiddenImports) throws IOException {
		try (Stream<Path> files = Files.walk(root)) {
			return files.filter(path -> path.toString().endsWith(".java")).flatMap(path -> lines(path)
					.filter(line -> forbiddenImports.stream().anyMatch(line.strip()::startsWith))
					.map(line -> path + ": " + line.strip())).toList();
		}
	}

	private static Stream<String> lines(Path path) {
		try {
			return Files.readAllLines(path).stream();
		}
		catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
