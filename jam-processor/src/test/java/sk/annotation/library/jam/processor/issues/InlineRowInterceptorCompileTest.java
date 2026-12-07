package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Interceptors for simple (row) conversions that are otherwise written inline.
 */
public class InlineRowInterceptorCompileTest {

	@Test
	public void interceptorIsCalledForEachCollectionElement() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.source("rowicpt.M", "package rowicpt;\n"
							+ "import java.util.*;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public abstract class M {\n"
							+ "  public List<String> log = new ArrayList<>();\n"
							+ "  public abstract List<String> toValue(List<Long> rows);\n"
							+ "  public abstract Map<String, String> toValueMap(Map<String, Long> rows);\n"
							+ "  protected void myInterceptor(Long in, String value) { log.add(in + \"->\" + value); }\n"
							+ "}\n")
					.source("rowicpt.Probe", "package rowicpt;\n"
							+ "import java.util.*;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    List<String> list = m.toValue(Arrays.asList(1L, 2L));\n"
							+ "    Map<String, String> map = m.toValueMap(Collections.singletonMap(\"k\", 3L));\n"
							+ "    return list + \":\" + map + \":\" + m.log;\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("[1, 2]:{k=3}:[1->1, 2->2, 3->3]", result.run("rowicpt.Probe"));
		}
	}

	@Test
	public void interceptorIsCalledForFieldConversion() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("rowfld.Src", "Long id", "Long count")
					.bean("rowfld.Dst", "String id", "Long count")
					.source("rowfld.M", "package rowfld;\n"
							+ "import java.util.*;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public abstract class M {\n"
							+ "  public List<String> log = new ArrayList<>();\n"
							+ "  public abstract Dst toDst(Src in);\n"
							+ "  protected void myInterceptor(Long in, String value) { log.add(in + \"->\" + value); }\n"
							+ "}\n")
					.source("rowfld.Probe", "package rowfld;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    Src s = new Src(); s.setId(7L); s.setCount(9L);\n"
							+ "    Dst d = m.toDst(s);\n"
							+ "    return d.getId() + \":\" + d.getCount() + \":\" + m.log;\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("7:9:[7->7]", result.run("rowfld.Probe"));
		}
	}

	@Test
	public void conversionStaysInlineWithoutInterceptor() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.source("rowinl.M", "package rowinl;\n"
							+ "import java.util.*;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public abstract class M {\n"
							+ "  public abstract List<String> toValue(List<Long> rows);\n"
							+ "  protected void otherInterceptor(Integer in, String value) { }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertFalse(result.generatedSource("rowinl.MJAMImpl").contains("Long in"), result::describe);
		}
	}
}
