package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every pair of supported date-time types (and ISO text) is converted by generated code, without field-by-field copying.
 */
public class DateTimeConversionsCompileTest {

	private static final Map<String, String> TYPES = new LinkedHashMap<>();
	static {
		TYPES.put("Text", "String");
		TYPES.put("UtilDate", "java.util.Date");
		TYPES.put("Timestamp", "java.sql.Timestamp");
		TYPES.put("SqlDate", "java.sql.Date");
		TYPES.put("SqlTime", "java.sql.Time");
		TYPES.put("Calendar", "java.util.Calendar");
		TYPES.put("Gregorian", "java.util.GregorianCalendar");
		TYPES.put("Xml", "javax.xml.datatype.XMLGregorianCalendar");
		TYPES.put("Instant", "java.time.Instant");
		TYPES.put("Zoned", "java.time.ZonedDateTime");
		TYPES.put("OffsetDateTime", "java.time.OffsetDateTime");
		TYPES.put("LocalDateTime", "java.time.LocalDateTime");
		TYPES.put("LocalDate", "java.time.LocalDate");
		TYPES.put("LocalTime", "java.time.LocalTime");
		TYPES.put("OffsetTime", "java.time.OffsetTime");
		TYPES.put("Year", "java.time.Year");
		TYPES.put("YearMonth", "java.time.YearMonth");
	}

	@Test
	public void everyPairCompilesWithoutDetectedProblem() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			StringBuilder mapper = new StringBuilder("package datetime;\n@sk.annotation.library.jam.annotations.Mapper\npublic interface M {\n");
			for (Map.Entry<String, String> type : TYPES.entrySet()) {
				compiler.bean("datetime.B" + type.getKey(), type.getValue() + " value");
				for (String target : TYPES.keySet()) {
					mapper.append("  B").append(target).append(" map").append(type.getKey()).append("To").append(target)
							.append("(B").append(type.getKey()).append(" in);\n");
				}
			}
			JamTestCompiler.Result result = compiler.source("datetime.M", mapper.append("}\n").toString()).compile();

			assertTrue(result.success, result::describe);
			String generated = result.generatedSource("datetime.MJAMImpl");
			assertNotNull(generated);
			assertFalse(generated.contains("detected problem"), generated);
			// Conversions are generated into the mapper, no runtime support is needed
			assertFalse(generated.contains("sk.annotation.library.jam.utils.DateTime"), generated);
			// Same immutable type is assigned, other pairs use the generated conversions only
			assertFalse(generated.contains("transf_toCalendar") || generated.contains("transf_toXMLGregorianCalendar"), generated);
		}
	}

	@Test
	public void customConversionInAbstractMapperReplacesDefault() throws Exception {
		assertCustomConversionIsUsed("customclass", "public abstract class M {\n"
				+ "  public abstract Out map(In in);\n"
				+ "  protected java.time.LocalDate firstDayOfMonth(java.util.Date value) {\n"
				+ "    return value == null ? null : value.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate().withDayOfMonth(1);\n"
				+ "  }\n"
				+ "}\n");
	}

	@Test
	public void customConversionInMapperInterfaceReplacesDefault() throws Exception {
		assertCustomConversionIsUsed("custominterface", "public interface M {\n"
				+ "  Out map(In in);\n"
				+ "  default java.time.LocalDate firstDayOfMonth(java.util.Date value) {\n"
				+ "    return value == null ? null : value.toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate().withDayOfMonth(1);\n"
				+ "  }\n"
				+ "}\n");
	}

	// Date -> LocalDate is custom, String -> LocalDate stays default
	private static void assertCustomConversionIsUsed(String pkg, String mapperBody) throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean(pkg + ".In", "java.util.Date created", "String day")
					.bean(pkg + ".Out", "java.time.LocalDate created", "java.time.LocalDate day")
					.source(pkg + ".M", "package " + pkg + ";\n@sk.annotation.library.jam.annotations.Mapper\n" + mapperBody)
					.source(pkg + ".Probe", "package " + pkg + ";\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    In in = new In();\n"
							+ "    in.setCreated(java.util.Date.from(java.time.LocalDate.of(2026, 12, 7).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()));\n"
							+ "    in.setDay(\"2026-12-24\");\n"
							+ "    Out out = new MJAMImpl().map(in);\n"
							+ "    return out.getCreated() + \"|\" + out.getDay();\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			String generated = result.generatedSource(pkg + ".MJAMImpl");
			assertTrue(generated.contains("firstDayOfMonth("), generated);
			assertFalse(generated.contains("dateTime_toZoned(java.util.Date value)"), generated);
			assertTrue(generated.contains("dateTime_toZoned(String value)"), generated);
			assertEquals("2026-12-01|2026-12-24", result.run(pkg + ".Probe"));
		}
	}
}
