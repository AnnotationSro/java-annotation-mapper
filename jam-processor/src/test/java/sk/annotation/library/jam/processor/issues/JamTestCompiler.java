package sk.annotation.library.jam.processor.issues;

import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.processor.AnnotationJamMapperProcessor;

import javax.tools.*;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Compiles test sources with the JAM processor in-process. Compilation errors and processor crashes are
 * returned as data, so issue tests can assert on them (generated code may not compile yet).
 */
final class JamTestCompiler implements AutoCloseable {
	private final Path tempDir;
	private final Map<String, String> sources = new LinkedHashMap<>();
	private final List<URLClassLoader> classLoaders = new ArrayList<>();

	JamTestCompiler() throws IOException {
		this.tempDir = Files.createTempDirectory("jam-issue");
	}

	JamTestCompiler source(String className, String code) {
		sources.put(className.replace('.', '/') + ".java", code);
		return this;
	}

	/** Adds a POJO with getters/setters; properties are given as "Type name" pairs. */
	JamTestCompiler bean(String className, String... properties) {
		int dot = className.lastIndexOf('.');
		StringBuilder sb = new StringBuilder("package ").append(className, 0, dot).append(";\n")
				.append("public class ").append(className.substring(dot + 1)).append(" {\n");
		for (String property : properties) {
			int space = property.lastIndexOf(' ');
			String type = property.substring(0, space);
			String name = property.substring(space + 1);
			String cap = Character.toUpperCase(name.charAt(0)) + name.substring(1);
			sb.append("  private ").append(type).append(' ').append(name).append(";\n")
					.append("  public ").append(type).append(" get").append(cap).append("() { return ").append(name).append("; }\n")
					.append("  public void set").append(cap).append("(").append(type).append(" v) { this.").append(name).append(" = v; }\n");
		}
		return source(className, sb.append("}\n").toString());
	}

	Result compile() throws IOException {
		Path sourceDir = tempDir.resolve("src");
		Path classesDir = tempDir.resolve("classes");
		Path generatedDir = tempDir.resolve("generated");
		Files.createDirectories(classesDir);
		Files.createDirectories(generatedDir);

		List<File> files = new ArrayList<>();
		for (Map.Entry<String, String> source : sources.entrySet()) {
			Path file = sourceDir.resolve(source.getKey());
			Files.createDirectories(file.getParent());
			Files.write(file, source.getValue().getBytes(StandardCharsets.UTF_8));
			files.add(file.toFile());
		}

		JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
		DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
		try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
			List<String> options = Arrays.asList(
					"-d", classesDir.toString(),
					"-s", generatedDir.toString(),
					"-cp", location(Mapper.class));
			JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, options, null,
					fileManager.getJavaFileObjectsFromFiles(files));
			task.setProcessors(Collections.singletonList(new AnnotationJamMapperProcessor()));
			boolean success;
			Throwable processorFailure = null;
			try {
				success = task.call();
			} catch (RuntimeException e) {
				// javac rethrows uncaught processor exceptions
				success = false;
				processorFailure = e;
			}
			return new Result(success, diagnostics.getDiagnostics(), processorFailure, generatedDir, classesDir);
		}
	}

	@Override
	public void close() throws IOException {
		for (URLClassLoader classLoader : classLoaders) {
			classLoader.close();
		}
		try (Stream<Path> paths = Files.walk(tempDir)) {
			paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
		}
	}

	private static String location(Class<?> cls) {
		try {
			return new File(cls.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	final class Result {
		final boolean success;
		final List<Diagnostic<? extends JavaFileObject>> diagnostics;
		final Throwable processorFailure;
		private final Path generatedDir;
		private final Path classesDir;

		private Result(boolean success, List<Diagnostic<? extends JavaFileObject>> diagnostics, Throwable processorFailure,
					   Path generatedDir, Path classesDir) {
			this.success = success;
			this.diagnostics = diagnostics;
			this.processorFailure = processorFailure;
			this.generatedDir = generatedDir;
			this.classesDir = classesDir;
		}

		List<Diagnostic<? extends JavaFileObject>> diagnostics(Diagnostic.Kind... kinds) {
			List<Diagnostic.Kind> accepted = Arrays.asList(kinds);
			return diagnostics.stream().filter(d -> accepted.contains(d.getKind())).collect(Collectors.toList());
		}

		String generatedSource(String className) throws IOException {
			Path file = generatedDir.resolve(className.replace('.', '/') + ".java");
			if (!Files.exists(file)) return null;
			return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
		}

		/** Invokes {@code public static Object run()} on a compiled class. */
		Object run(String className) throws Exception {
			URLClassLoader classLoader = new URLClassLoader(new URL[]{classesDir.toUri().toURL()}, JamTestCompiler.class.getClassLoader());
			classLoaders.add(classLoader);
			return classLoader.loadClass(className).getMethod("run").invoke(null);
		}

		String describe() {
			StringBuilder sb = new StringBuilder("success=").append(success);
			if (processorFailure != null) sb.append("\nprocessor failure: ").append(rootCause(processorFailure));
			for (Diagnostic<? extends JavaFileObject> d : diagnostics) {
				sb.append("\n").append(d.getKind()).append(": ")
						.append(d.getSource() == null ? "" : d.getSource().getName() + ":" + d.getLineNumber() + " ")
						.append(d.getMessage(Locale.ENGLISH));
			}
			return sb.toString();
		}

		private String rootCause(Throwable t) {
			while (t.getCause() != null && t.getCause() != t) t = t.getCause();
			return t.toString();
		}
	}
}
