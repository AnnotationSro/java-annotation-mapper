package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unmappable fields are reported by the compiler on the mapper, according to {@code ConfigErrorReporting}:
 * a missing counterpart is only a note, a field without getter/setter is a warning.
 */
public class ErrorReportingCompileTest {

	private static final String JAM_MESSAGE = "JAM cannot map field";

	private static final String SOURCE = "package %s;\n"
			+ "public class S {\n"
			+ "  private String onlyInSource;\n"
			+ "  private String readOnly;\n"
			+ "  public String getOnlyInSource() { return onlyInSource; }\n"
			+ "  public void setOnlyInSource(String v) { onlyInSource = v; }\n"
			+ "  public String getReadOnly() { return readOnly; }\n"
			+ "  public void setReadOnly(String v) { readOnly = v; }\n"
			+ "}\n";
	private static final String TARGET = "package %s;\n"
			+ "public class D {\n"
			+ "  private String other;\n"
			+ "  private String readOnly;\n"
			+ "  public void setOther(String v) { other = v; }\n"
			+ "  public String getReadOnly() { return readOnly; }\n"
			+ "}\n";

	private static JamTestCompiler.Result compile(JamTestCompiler compiler, String pkg, String mapperAnnotation) throws Exception {
		return compiler
				.source(pkg + ".S", String.format(SOURCE, pkg))
				.source(pkg + ".D", String.format(TARGET, pkg))
				.source(pkg + ".M", "package " + pkg + ";\n"
						+ "import sk.annotation.library.jam.annotations.enums.ConfigErrorReporting;\n"
						+ mapperAnnotation + "\n"
						+ "public interface M { D toD(S s); }\n")
				.compile();
	}

	@Test
	public void missingCounterpartIsNoteAndMissingAccessorIsWarning() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compile(compiler, "reportwarning", "@sk.annotation.library.jam.annotations.Mapper");

			assertTrue(result.success, result::describe);
			List<Diagnostic<? extends JavaFileObject>> notes = jamDiagnostics(result, Diagnostic.Kind.NOTE);
			List<Diagnostic<? extends JavaFileObject>> warnings = jamDiagnostics(result, Diagnostic.Kind.WARNING, Diagnostic.Kind.MANDATORY_WARNING);

			assertTrue(mentions(notes, "'onlyInSource' -> ?"), result::describe);
			assertTrue(mentions(notes, "? -> 'other'"), result::describe);
			assertFalse(mentions(notes, "'readOnly'"), result::describe);

			assertEquals(1, warnings.size(), result::describe);
			assertTrue(mentions(warnings, "'readOnly' -> 'readOnly'"), result::describe);
			assertTrue(mentions(warnings, "destination is not writable"), result::describe);

			assertTrue(notes.stream().allMatch(ErrorReportingCompileTest::isOnMapper), result::describe);
			assertTrue(warnings.stream().allMatch(ErrorReportingCompileTest::isOnMapper), result::describe);
		}
	}

	@Test
	public void unmappedFieldIsReportedAsErrorOnMapper() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compile(compiler, "reporterror",
					"@sk.annotation.library.jam.annotations.Mapper(defaultErrorConfig = ConfigErrorReporting.COMPILATION_ERROR)");

			assertFalse(result.success, result::describe);
			List<Diagnostic<? extends JavaFileObject>> errors = jamDiagnostics(result, Diagnostic.Kind.ERROR);
			assertTrue(mentions(errors, "'onlyInSource'"), result::describe);
			assertTrue(mentions(errors, "'readOnly'"), result::describe);
			assertTrue(errors.stream().allMatch(ErrorReportingCompileTest::isOnMapper), result::describe);
		}
	}

	@Test
	public void noReportKeepsCompilationSilent() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compile(compiler, "reportnone",
					"@sk.annotation.library.jam.annotations.Mapper(defaultErrorConfig = ConfigErrorReporting.NO_REPORT)");

			assertTrue(result.success, result::describe);
			assertTrue(jamDiagnostics(result, Diagnostic.Kind.values()).isEmpty(), result::describe);
		}
	}

	@Test
	public void fieldMappedFromAnotherInputIsNotReported() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("aggregation.A", "String fromA")
					.bean("aggregation.B", "String fromB")
					.bean("aggregation.Out", "String fromA", "String fromB", "String nowhere")
					.source("aggregation.M", "package aggregation;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public interface M { Out merge(A a, B b); }\n")
					.compile();

			assertTrue(result.success, result::describe);
			List<Diagnostic<? extends JavaFileObject>> reported = jamDiagnostics(result, Diagnostic.Kind.values());
			assertFalse(mentions(reported, "'fromA'"), result::describe);
			assertFalse(mentions(reported, "'fromB'"), result::describe);
			assertTrue(mentions(jamDiagnostics(result, Diagnostic.Kind.NOTE), "? -> 'nowhere'"), result::describe);
		}
	}

	private static List<Diagnostic<? extends JavaFileObject>> jamDiagnostics(JamTestCompiler.Result result, Diagnostic.Kind... kinds) {
		return result.diagnostics(kinds).stream()
				.filter(d -> d.getMessage(Locale.ENGLISH).contains(JAM_MESSAGE))
				.collect(Collectors.toList());
	}

	private static boolean isOnMapper(Diagnostic<? extends JavaFileObject> diagnostic) {
		return diagnostic.getSource() != null && diagnostic.getSource().getName().endsWith("M.java");
	}

	private static boolean mentions(List<Diagnostic<? extends JavaFileObject>> diagnostics, String text) {
		return diagnostics.stream().anyMatch(d -> d.getMessage(Locale.ENGLISH).contains(text));
	}
}
