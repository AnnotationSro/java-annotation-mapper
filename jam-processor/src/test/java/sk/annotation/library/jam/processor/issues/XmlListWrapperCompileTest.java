package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import javax.tools.Diagnostic;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JAXB-style list wrappers and getter-only collections; arrays as a regression guard.
 */
public class XmlListWrapperCompileTest {

	private static final String ORDER_XML = "package %s;\n"
			+ "import java.util.*;\n"
			+ "public class OrderXml {\n"
			+ "  protected OrderXml.Items items;\n"
			+ "  protected List<String> tag;\n"
			+ "  public Items getItems() { return items; }\n"
			+ "  public void setItems(Items v) { items = v; }\n"
			+ "  public List<String> getTag() { if (tag == null) tag = new ArrayList<>(); return tag; }\n"
			+ "  public static class Items {\n"
			+ "    protected List<ItemXml> item;\n"
			+ "    public List<ItemXml> getItem() { if (item == null) item = new ArrayList<>(); return item; }\n"
			+ "  }\n"
			+ "}\n";

	@Test
	public void listWrapperAndGetterOnlyCollectionAreMappedWithoutWarnings() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("xmlwrap.ItemXml", "String name")
					.bean("xmlwrap.ItemDto", "String name")
					.source("xmlwrap.OrderXml", String.format(ORDER_XML, "xmlwrap"))
					.bean("xmlwrap.OrderDto", "java.util.List<ItemDto> items", "java.util.List<String> tag")
					.source("xmlwrap.M", "package xmlwrap;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public interface M {\n"
							+ "  OrderDto toDto(OrderXml in);\n"
							+ "  OrderXml toXml(OrderDto in);\n"
							+ "}\n")
					.source("xmlwrap.Probe", "package xmlwrap;\n"
							+ "import java.util.*;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    ItemDto i = new ItemDto(); i.setName(\"a\");\n"
							+ "    OrderDto dto = new OrderDto(); dto.setItems(Arrays.asList(i)); dto.setTag(Arrays.asList(\"t\"));\n"
							+ "    OrderXml xml = m.toXml(dto);\n"
							+ "    OrderDto back = m.toDto(xml);\n"
							+ "    return xml.getItems().getItem().get(0).getName() + \":\" + xml.getTag()\n"
							+ "        + \":\" + back.getItems().get(0).getName() + \":\" + back.getTag();\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertTrue(result.diagnostics(Diagnostic.Kind.WARNING, Diagnostic.Kind.MANDATORY_WARNING).isEmpty(), result::describe);
			assertTrue(result.diagnostics(Diagnostic.Kind.NOTE).stream()
					.noneMatch(d -> d.getMessage(Locale.ENGLISH).contains("JAM cannot map")), result::describe);
			assertEquals("a:[t]:a:[t]", result.run("xmlwrap.Probe"));
		}
	}

	@Test
	public void getterOnlyCollectionRespectsOldValueIsNull() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("xmlold.ItemXml", "String name")
					.source("xmlold.OrderXml", String.format(ORDER_XML, "xmlold"))
					.bean("xmlold.OrderDto", "java.util.List<String> tag")
					.source("xmlold.M", "package xmlold;\n"
							+ "import sk.annotation.library.jam.annotations.*;\n"
							+ "import sk.annotation.library.jam.annotations.enums.ApplyFieldStrategy;\n"
							+ "@Mapper\n"
							+ "public interface M {\n"
							+ "  @MapperConfig(applyWhen = ApplyFieldStrategy.OLDVALUE_IS_NULL)\n"
							+ "  OrderXml update(OrderDto in, @Return OrderXml out);\n"
							+ "}\n")
					.source("xmlold.Probe", "package xmlold;\n"
							+ "import java.util.*;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    OrderDto dto = new OrderDto(); dto.setTag(Arrays.asList(\"new\"));\n"
							+ "    OrderXml empty = m.update(dto, new OrderXml());\n"
							+ "    OrderXml filled = new OrderXml(); filled.getTag().add(\"old\");\n"
							+ "    m.update(dto, filled);\n"
							+ "    return empty.getTag() + \":\" + filled.getTag();\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("[new]:[old]", result.run("xmlold.Probe"));
		}
	}

	// Immutable or computed collections must not be cleared (UnsupportedOperationException) - reported as before
	@Test
	public void getterOnlyCollectionWithFinalFieldIsNotFilled() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("xmlfinal.Dto", "java.util.List<String> tag")
					.source("xmlfinal.Immutable", "package xmlfinal;\n"
							+ "import java.util.*;\n"
							+ "public class Immutable {\n"
							+ "  private final List<String> tag = new ArrayList<>();\n"
							+ "  public List<String> getTag() { return Collections.unmodifiableList(tag); }\n"
							+ "}\n")
					.source("xmlfinal.M", "package xmlfinal;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public interface M { Immutable toImmutable(Dto in); }\n")
					.source("xmlfinal.Probe", "package xmlfinal;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    Dto dto = new Dto(); dto.setTag(java.util.Arrays.asList(\"t\"));\n"
							+ "    return new MJAMImpl().toImmutable(dto).getTag();\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertTrue(result.diagnostics(Diagnostic.Kind.WARNING).stream()
					.anyMatch(d -> d.getMessage(Locale.ENGLISH).contains("'tag' -> 'tag'")), result::describe);
			assertEquals("[]", String.valueOf(result.run("xmlfinal.Probe")));
		}
	}

	@Test
	public void arrays() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("arrays.O1", "String a")
					.bean("arrays.O2", "String a")
					.source("arrays.M", "package arrays;\n"
							+ "import java.util.List;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public abstract class M {\n"
							+ "  public abstract String[] strings(String[] in);\n"
							+ "  public abstract O2[] objects(O1[] in);\n"
							+ "  public abstract List<O2> arrayToList(O1[] in);\n"
							+ "  public abstract O2[] listToArray(List<O1> in);\n"
							+ "}\n")
					.source("arrays.Probe", "package arrays;\n"
							+ "import java.util.*;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    O1 o = new O1(); o.setA(\"q\");\n"
							+ "    return Arrays.toString(m.strings(new String[]{\"s\"}))\n"
							+ "        + \":\" + m.objects(new O1[]{o})[0].getA()\n"
							+ "        + \":\" + m.arrayToList(new O1[]{o}).get(0).getA()\n"
							+ "        + \":\" + m.listToArray(Collections.singletonList(o))[0].getA();\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("[s]:q:q:q", result.run("arrays.Probe"));
		}
	}
}
