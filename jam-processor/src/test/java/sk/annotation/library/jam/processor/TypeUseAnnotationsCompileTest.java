package sk.annotation.library.jam.processor;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.annotations.Mapper;

import javax.annotation.processing.Processor;
import javax.tools.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * javac attaches type-use annotations to types read from bytecode with -XDaddTypeAnnotationsToSymbol=true
 * (JDK 21.0.8+, 17.0.19+, default on JDK 22+). Older javac ignores the flag, so the test passes trivially there.
 */
public class TypeUseAnnotationsCompileTest {

	private static final String NULLABLE = "package demo.dto;\n"
			+ "@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.CLASS)\n"
			+ "@java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE_USE)\n"
			+ "public @interface Nullable {}\n";

	private static final String ITEM = "package demo.dto;\n"
			+ "public class Item {\n"
			+ "  private String name;\n"
			+ "  public String getName() { return name; }\n"
			+ "  public void setName(String name) { this.name = name; }\n"
			+ "}\n";

	private static final String OUTER = "package demo.dto;\n"
			+ "public class Outer {\n"
			+ "  public static class Inner {\n"
			+ "    private String value;\n"
			+ "    public String getValue() { return value; }\n"
			+ "    public void setValue(String value) { this.value = value; }\n"
			+ "  }\n"
			+ "}\n";

	private static String dto(String className) {
		return "package demo.dto;\n"
				+ "import java.util.*;\n"
				+ "public class " + className + " {\n"
				+ property("@Nullable Map<String, Boolean>", "flags")
				+ property("@Nullable List<Item>", "items")
				+ property("List<@Nullable Item>", "nullableItems")
				+ property("@Nullable Item[]", "itemArray")
				+ property("Item @Nullable []", "nullableArray")
				+ property("Outer.@Nullable Inner", "inner")
				+ property("@Nullable Item", "item")
				+ "}\n";
	}

	private static String property(String type, String name) {
		String capitalized = Character.toUpperCase(name.charAt(0)) + name.substring(1);
		return "  private " + type + " " + name + ";\n"
				+ "  public " + type + " get" + capitalized + "() { return " + name + "; }\n"
				+ "  public void set" + capitalized + "(" + type + " " + name + ") { this." + name + " = " + name + "; }\n";
	}

	private static final String MAPPER = "package demo.mapper;\n"
			+ "import demo.dto.Source;\n"
			+ "import demo.dto.Target;\n"
			+ "import sk.annotation.library.jam.annotations.Mapper;\n"
			+ "@Mapper\n"
			+ "public abstract class DemoMapper {\n"
			+ "  public abstract Target toTarget(Source source);\n"
			+ "}\n";

	private Path tempDir;

	@Test
	public void generatedCodeIgnoresTypeUseAnnotationsFromBytecode() throws IOException {
		tempDir = Files.createTempDirectory("jam-type-use");
		try {
			assertGeneratedCodeIgnoresTypeUseAnnotations();
		} finally {
			try (Stream<Path> paths = Files.walk(tempDir)) {
				paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
			}
		}
	}

	private void assertGeneratedCodeIgnoresTypeUseAnnotations() throws IOException {
		Path dtoClasses = tempDir.resolve("dto-classes");
		Map<String, String> dtoSources = new LinkedHashMap<>();
		dtoSources.put("demo/dto/Nullable.java", NULLABLE);
		dtoSources.put("demo/dto/Item.java", ITEM);
		dtoSources.put("demo/dto/Outer.java", OUTER);
		dtoSources.put("demo/dto/Source.java", dto("Source"));
		dtoSources.put("demo/dto/Target.java", dto("Target"));
		compile(tempDir.resolve("dto-src"), dtoSources, dtoClasses, null, Collections.<String>emptyList());

		String withAnnotations = compileMapper("with", dtoClasses, true);
		String withoutAnnotations = compileMapper("without", dtoClasses, false);

		Assertions.assertFalse(Pattern.compile("@[\\w.]*Nullable").matcher(withAnnotations).find(), withAnnotations);
		Assertions.assertEquals(withoutDateLine(withoutAnnotations), withoutDateLine(withAnnotations));
	}

	private String compileMapper(String name, Path dtoClasses, boolean addTypeAnnotations) throws IOException {
		Path generated = tempDir.resolve(name + "-generated");
		Files.createDirectories(generated);
		String classpath = dtoClasses + File.pathSeparator + location(Mapper.class);
		compile(tempDir.resolve(name + "-src"), Collections.singletonMap("demo/mapper/DemoMapper.java", MAPPER),
				tempDir.resolve(name + "-classes"), new AnnotationJamMapperProcessor(),
				Arrays.asList("-cp", classpath, "-s", generated.toString(),
						"-XDaddTypeAnnotationsToSymbol=" + addTypeAnnotations));
		return new String(Files.readAllBytes(generated.resolve("demo/mapper/DemoMapperJAMImpl.java")), StandardCharsets.UTF_8);
	}

	private static String withoutDateLine(String source) {
		return source.replaceAll("date\\s*=\\s*\"[^\"]*\"", "date = \"\"");
	}

	private static String location(Class<?> cls) {
		try {
			return new File(cls.getProtectionDomain().getCodeSource().getLocation().toURI()).getPath();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	private static void compile(Path sourceDir, Map<String, String> sources, Path outputDir,
								Processor processor, List<String> extraOptions) throws IOException {
		List<File> files = new ArrayList<>();
		for (Map.Entry<String, String> source : sources.entrySet()) {
			Path file = sourceDir.resolve(source.getKey());
			Files.createDirectories(file.getParent());
			Files.write(file, source.getValue().getBytes(StandardCharsets.UTF_8));
			files.add(file.toFile());
		}
		Files.createDirectories(outputDir);

		JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
		DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
		try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, StandardCharsets.UTF_8)) {
			List<String> options = new ArrayList<>(Arrays.asList("-d", outputDir.toString()));
			options.addAll(extraOptions);
			if (processor == null) options.add("-proc:none");
			JavaCompiler.CompilationTask task = compiler.getTask(null, fileManager, diagnostics, options, null,
					fileManager.getJavaFileObjectsFromFiles(files));
			if (processor != null) task.setProcessors(Collections.singletonList(processor));
			boolean success = task.call();
			Assertions.assertTrue(success, () -> diagnostics.getDiagnostics().toString());
		}
	}
}
