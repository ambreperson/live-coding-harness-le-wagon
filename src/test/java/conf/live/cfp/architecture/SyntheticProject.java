package conf.live.cfp.architecture;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;

/**
 * A few classes written as source text, compiled against the test classpath and imported by ArchUnit. It lets a rule be
 * evaluated against a deliberate violation without touching production code, and without leaving classes on the test
 * classpath (where Spring's component scan of {@code conf.live.cfp} would find them).
 */
final class SyntheticProject {

	private final Map<String, String> sources = new LinkedHashMap<>();

	/** Adds {@code declaration} (the class, interface or record, with its imports if any) as {@code qualifiedName}. */
	SyntheticProject with(String qualifiedName, String declaration) {
		int lastDot = qualifiedName.lastIndexOf('.');
		sources.put(qualifiedName, "package " + qualifiedName.substring(0, lastDot) + "; " + declaration);
		return this;
	}

	JavaClasses compileAndImport() {
		Path directory = null;
		try {
			directory = Files.createTempDirectory("synthetic-project");
			Path classes = Files.createDirectory(directory.resolve("classes"));
			compile(directory.resolve("src"), classes);
			return new ClassFileImporter().importPath(classes);
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		finally {
			delete(directory);
		}
	}

	private void compile(Path sourceRoot, Path classes) throws IOException {
		List<Path> files = new ArrayList<>();
		for (Map.Entry<String, String> source : sources.entrySet()) {
			Path file = sourceRoot.resolve(source.getKey().replace('.', '/') + ".java");
			Files.createDirectories(file.getParent());
			files.add(Files.writeString(file, source.getValue()));
		}
		JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
		DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
		try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, null)) {
			List<String> options = List.of("-proc:none", "-d", classes.toString(), "-classpath", System.getProperty("java.class.path"));
			boolean compiled = compiler.getTask(null, fileManager, diagnostics, options, null,
					fileManager.getJavaFileObjectsFromPaths(files)).call();
			if (!compiled) {
				throw new IllegalStateException("Synthetic project does not compile: " + diagnostics.getDiagnostics().stream()
						.filter(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR).map(Object::toString).toList());
			}
		}
	}

	private static void delete(Path directory) {
		if (directory == null) {
			return;
		}
		try (Stream<Path> paths = Files.walk(directory)) {
			paths.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
		}
		catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
