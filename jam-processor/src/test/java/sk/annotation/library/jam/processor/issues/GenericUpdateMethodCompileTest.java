package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import javax.tools.Diagnostic;
import javax.tools.JavaFileObject;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Generic update methods {@code <T extends Dto> T m(Src in, T dto)}: the passed instance is updated and returned.
 */
public class GenericUpdateMethodCompileTest {

	private static final String NULLABLE = "package %s;\n"
			+ "@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.CLASS)\n"
			+ "@java.lang.annotation.Target(java.lang.annotation.ElementType.TYPE_USE)\n"
			+ "public @interface Nullable {}\n";

	@Test
	public void genericTargetIsUpdatedInPlace() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("genupd.ClientInfo", "String name")
					.bean("genupd.ClientInfoDTO", "String name")
					.source("genupd.ExtendedDTO", "package genupd;\n"
							+ "public class ExtendedDTO extends ClientInfoDTO {\n"
							+ "  private String extra = \"keep\";\n"
							+ "  public String getExtra() { return extra; }\n"
							+ "}\n")
					.source("genupd.M", "package genupd;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public abstract class M {\n"
							+ "  abstract public <T extends ClientInfoDTO> T entity2Dto(ClientInfo ci, T dto);\n"
							+ "}\n")
					.source("genupd.Probe", "package genupd;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    ClientInfo ci = new ClientInfo(); ci.setName(\"n\");\n"
							+ "    ExtendedDTO dto = new ExtendedDTO();\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    ExtendedDTO ret = m.entity2Dto(ci, dto);\n"
							+ "    return (ret == dto) + \":\" + ret.getName() + \":\" + ret.getExtra() + \":\" + (m.entity2Dto(null, dto) == dto);\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("true:n:keep:true", result.run("genupd.Probe"));
		}
	}

	@Test
	public void genericUpdateWithNullableContextAndInstanceFactory() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.source("genctx.Nullable", String.format(NULLABLE, "genctx"))
					.source("genctx.Address", "package genctx;\n"
							+ "public class Address {\n"
							+ "  private Long id; private @Nullable String city;\n"
							+ "  public Long getId() { return id; } public void setId(Long v) { id = v; }\n"
							+ "  public @Nullable String getCity() { return city; } public void setCity(@Nullable String v) { city = v; }\n"
							+ "}\n")
					.source("genctx.AddressDTO", "package genctx;\n"
							+ "public class AddressDTO {\n"
							+ "  private Long id; private @Nullable String city; private @Nullable String note;\n"
							+ "  public Long getId() { return id; } public void setId(Long v) { id = v; }\n"
							+ "  public @Nullable String getCity() { return city; } public void setCity(@Nullable String v) { city = v; }\n"
							+ "  public @Nullable String getNote() { return note; } public void setNote(@Nullable String v) { note = v; }\n"
							+ "}\n")
					.source("genctx.Client", "package genctx;\n"
							+ "import java.util.List;\n"
							+ "public class Client {\n"
							+ "  private @Nullable String name; private @Nullable Address address; private @Nullable List<@Nullable Address> others;\n"
							+ "  public @Nullable String getName() { return name; } public void setName(@Nullable String v) { name = v; }\n"
							+ "  public @Nullable Address getAddress() { return address; } public void setAddress(@Nullable Address v) { address = v; }\n"
							+ "  public @Nullable List<@Nullable Address> getOthers() { return others; } public void setOthers(@Nullable List<@Nullable Address> v) { others = v; }\n"
							+ "}\n")
					.source("genctx.ClientDTO", "package genctx;\n"
							+ "import java.util.List;\n"
							+ "public class ClientDTO {\n"
							+ "  private @Nullable String name; private @Nullable AddressDTO address; private @Nullable List<@Nullable AddressDTO> others; private @Nullable String tenant;\n"
							+ "  public @Nullable String getName() { return name; } public void setName(@Nullable String v) { name = v; }\n"
							+ "  public @Nullable AddressDTO getAddress() { return address; } public void setAddress(@Nullable AddressDTO v) { address = v; }\n"
							+ "  public @Nullable List<@Nullable AddressDTO> getOthers() { return others; } public void setOthers(@Nullable List<@Nullable AddressDTO> v) { others = v; }\n"
							+ "  public @Nullable String getTenant() { return tenant; } public void setTenant(@Nullable String v) { tenant = v; }\n"
							+ "}\n")
					.source("genctx.ExtendedClientDTO", "package genctx;\n"
							+ "public class ExtendedClientDTO extends ClientDTO {\n"
							+ "  private String extra = \"keep\";\n"
							+ "  public String getExtra() { return extra; }\n"
							+ "}\n")
					.source("genctx.M", "package genctx;\n"
							+ "import sk.annotation.library.jam.annotations.*;\n"
							+ "import java.util.*;\n"
							+ "@Mapper\n"
							+ "@MapperConfig(fieldIgnore = @FieldIgnore({\"tenant\", \"note\"}))\n"
							+ "public abstract class M {\n"
							+ "  public final List<String> calls = new ArrayList<>();\n"
							+ "  public final Map<Long, AddressDTO> store = new HashMap<>();\n"
							+ "  public abstract <T extends ClientDTO> @Nullable T update(@Nullable Client in, @Nullable T dto, @Context(\"tenant\") @Nullable String tenant);\n"
							+ "  @InstanceFactory\n"
							+ "  protected @Nullable AddressDTO findAddress(@Nullable Address in, @Context(\"tenant\") @Nullable String tenant) {\n"
							+ "    calls.add(\"factory:\" + in.getId() + \":\" + tenant);\n"
							+ "    return store.get(in.getId());\n"
							+ "  }\n"
							+ "  protected void stampTenant(@Nullable Client in, @Nullable ClientDTO dto, @Context(\"tenant\") @Nullable String tenant) {\n"
							+ "    calls.add(\"interceptor:\" + tenant);\n"
							+ "    dto.setTenant(tenant);\n"
							+ "  }\n"
							+ "}\n")
					.source("genctx.Probe", "package genctx;\n"
							+ "import java.util.*;\n"
							+ "public class Probe {\n"
							+ "  static Address address(Long id, String city) { Address a = new Address(); a.setId(id); a.setCity(city); return a; }\n"
							+ "  public static Object run() {\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    AddressDTO stored = new AddressDTO(); stored.setId(1L); stored.setNote(\"kept\");\n"
							+ "    m.store.put(1L, stored);\n"
							+ "    Client c = new Client(); c.setName(\"n\"); c.setAddress(address(1L, \"BA\"));\n"
							+ "    c.setOthers(Arrays.asList(address(2L, \"KE\"), null));\n"
							+ "    ExtendedClientDTO dto = new ExtendedClientDTO();\n"
							+ "    ExtendedClientDTO ret = m.update(c, dto, \"t1\");\n"
							+ "    return (ret == dto) + \":\" + ret.getName() + \":\" + ret.getExtra() + \":\" + ret.getTenant()\n"
							+ "        + \"|\" + (ret.getAddress() == stored) + \":\" + stored.getCity() + \":\" + stored.getNote()\n"
							+ "        + \"|\" + ret.getOthers().get(0).getCity() + \":\" + ret.getOthers().get(1)\n"
							+ "        + \"|\" + m.calls;\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertFalse(result.generatedSource("genctx.MJAMImpl").contains("Nullable"), result::describe);
			assertEquals("true:n:keep:t1|true:BA:kept|KE:null|[factory:1:t1, factory:2:t1, interceptor:t1]", result.run("genctx.Probe"));
		}
	}

	@Test
	public void nullTargetIsCreatedByBoundConstructor() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compileGenericUpdate(compiler, "gennew", "public class B", "");

			assertTrue(result.success, result::describe);
			assertTrue(result.diagnostics(Diagnostic.Kind.WARNING, Diagnostic.Kind.MANDATORY_WARNING).isEmpty(), result::describe);
			assertTrue(result.generatedSource("gennew.MJAMImpl").contains("(T) new B()"), result::describe);
			assertEquals("B:n", result.run("gennew.Probe"));
		}
	}

	@Test
	public void abstractBoundGeneratesThrowingMethodAndWarning() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compileGenericUpdate(compiler, "genabs", "public abstract class B", "");

			assertTrue(result.success, result::describe);
			List<Diagnostic<? extends JavaFileObject>> warnings = result.diagnostics(Diagnostic.Kind.WARNING, Diagnostic.Kind.MANDATORY_WARNING);
			assertEquals(1, warnings.size(), result::describe);
			assertTrue(warnings.get(0).getMessage(Locale.ENGLISH).contains("'createInstance_B()'"), result::describe);
			assertTrue(result.generatedSource("genabs.MJAMImpl").contains("throw new IllegalStateException(\"Missing constructor: genabs.B\")"), result::describe);
			assertEquals("IllegalStateException: Missing constructor: genabs.B", result.run("genabs.Probe"));
		}
	}

	@Test
	public void mapperMethodProvidesInstanceForAbstractBound() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compileGenericUpdate(compiler, "genown", "public abstract class B",
					"  protected B create() { return new C(); }\n");

			assertTrue(result.success, result::describe);
			assertTrue(result.diagnostics(Diagnostic.Kind.WARNING, Diagnostic.Kind.MANDATORY_WARNING).isEmpty(), result::describe);
			assertEquals("C:n", result.run("genown.Probe"));
		}
	}

	@Test
	public void genericDeclaredBeforePlainMethodForSameTypes() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compileGenericAndPlain(compiler, "genplain0",
					"  public abstract <T extends B> T update(A in, T dto);\n  public abstract B toB(A in);\n");

			assertTrue(result.success, result::describe);
			assertSharedMethodIsGeneric(result.generatedSource("genplain0.MJAMImpl"), "B");
			assertEquals("n:true:n", result.run("genplain0.Probe"));
		}
	}

	@Test
	public void plainDeclaredBeforeGenericMethodForSameTypes() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compileGenericAndPlain(compiler, "genplain1",
					"  public abstract B toB(A in);\n  public abstract <T extends B> T update(A in, T dto);\n");

			assertTrue(result.success, result::describe);
			assertSharedMethodIsGeneric(result.generatedSource("genplain1.MJAMImpl"), "B");
			assertEquals("n:true:n", result.run("genplain1.Probe"));
		}
	}

	@Test
	public void wildcardListDeclaredBeforeGenericMethod() throws Exception {
		for (String pkg : new String[]{"genlist0", "genlist1"}) {
			String list = "  abstract public java.util.List<? extends B> convList(java.util.List<? extends A> values);\n";
			String generic = "  abstract public <T extends B> T conv(A in, T ret);\n";
			try (JamTestCompiler compiler = new JamTestCompiler()) {
				JamTestCompiler.Result result = compiler
						.bean(pkg + ".A", "String name")
						.bean(pkg + ".B", "String name")
						.source(pkg + ".M", "package " + pkg + ";\n"
								+ "@sk.annotation.library.jam.annotations.Mapper\n"
								+ "public abstract class M {\n"
								+ (pkg.endsWith("0") ? list + generic : generic + list)
								+ "}\n")
						.source(pkg + ".Probe", "package " + pkg + ";\n"
								+ "public class Probe {\n"
								+ "  public static Object run() {\n"
								+ "    A a = new A(); a.setName(\"n\");\n"
								+ "    M m = new MJAMImpl();\n"
								+ "    B b = new B();\n"
								+ "    return m.convList(java.util.Collections.singletonList(a)).get(0).getName()\n"
								+ "        + \":\" + (m.conv(a, b) == b) + \":\" + b.getName() + \":\" + m.conv(a, null).getName();\n"
								+ "  }\n"
								+ "}\n")
						.compile();

				assertTrue(result.success, result::describe);
				assertSharedMethodIsGeneric(result.generatedSource(pkg + ".MJAMImpl"), "B");
				assertEquals("n:true:n:n", result.run(pkg + ".Probe"), pkg);
			}
		}
	}

	@Test
	public void instanceFactoryIsUsedByPlainAndGenericMethodInAnyOrder() throws Exception {
		String plain = "  public abstract B toB(A in);\n";
		String generic = "  public abstract <T extends B> T update(A in, T dto);\n";
		for (String pkg : new String[]{"genfac0", "genfac1"}) {
			try (JamTestCompiler compiler = new JamTestCompiler()) {
				JamTestCompiler.Result result = compiler
						.bean(pkg + ".A", "String name")
						.bean(pkg + ".B", "String name")
						.source(pkg + ".M", "package " + pkg + ";\n"
								+ "@sk.annotation.library.jam.annotations.Mapper\n"
								+ "public abstract class M {\n"
								+ "  public final B stored = new B();\n"
								+ (pkg.endsWith("0") ? plain + generic : generic + plain)
								+ "  @sk.annotation.library.jam.annotations.InstanceFactory\n"
								+ "  protected B find(A in) { return stored; }\n"
								+ "}\n")
						.source(pkg + ".Probe", "package " + pkg + ";\n"
								+ "public class Probe {\n"
								+ "  public static Object run() {\n"
								+ "    A a = new A(); a.setName(\"n\");\n"
								+ "    M m = new MJAMImpl();\n"
								+ "    B other = new B();\n"
								+ "    return (m.toB(a) == m.stored) + \":\" + (m.update(a, null) == m.stored) + \":\" + (m.update(a, other) == other);\n"
								+ "  }\n"
								+ "}\n")
						.compile();

				assertTrue(result.success, result::describe);
				assertSharedMethodIsGeneric(result.generatedSource(pkg + ".MJAMImpl"), "B");
				assertEquals("true:true:true", result.run(pkg + ".Probe"), pkg);
			}
		}
	}

	// One shared method for plain and generic callers, called without a cast
	private static void assertSharedMethodIsGeneric(String generated, String bound) {
		assertTrue(generated.contains("protected <T extends " + bound + "> T transf("), generated);
		assertEquals(1, generated.split("T transf\\(|" + bound + " transf_to" + bound + "\\(", -1).length - 1, generated);
		assertFalse(generated.contains("= (T) transf"), generated);
	}

	// update(in, null) has to create the target
	private static JamTestCompiler.Result compileGenericUpdate(JamTestCompiler compiler, String pkg, String bDeclaration, String mapperBody) throws Exception {
		return compiler
				.bean(pkg + ".A", "String name")
				.source(pkg + ".B", "package " + pkg + ";\n"
						+ bDeclaration + " {\n"
						+ "  private String name;\n"
						+ "  public String getName() { return name; } public void setName(String v) { name = v; }\n"
						+ "}\n")
				.source(pkg + ".C", "package " + pkg + ";\npublic class C extends B { }\n")
				.source(pkg + ".M", "package " + pkg + ";\n"
						+ "@sk.annotation.library.jam.annotations.Mapper\n"
						+ "public abstract class M {\n"
						+ "  public abstract <T extends B> T update(A in, T dto);\n"
						+ mapperBody
						+ "}\n")
				.source(pkg + ".Probe", "package " + pkg + ";\n"
						+ "public class Probe {\n"
						+ "  public static Object run() {\n"
						+ "    A a = new A(); a.setName(\"n\");\n"
						+ "    try {\n"
						+ "      B b = new MJAMImpl().update(a, null);\n"
						+ "      return b.getClass().getSimpleName() + \":\" + b.getName();\n"
						+ "    } catch (IllegalStateException e) {\n"
						+ "      return \"IllegalStateException: \" + e.getMessage();\n"
						+ "    }\n"
						+ "  }\n"
						+ "}\n")
				.compile();
	}

	private static JamTestCompiler.Result compileGenericAndPlain(JamTestCompiler compiler, String pkg, String methods) throws Exception {
		return compiler
				.bean(pkg + ".A", "String name")
				.bean(pkg + ".B", "String name")
				.source(pkg + ".M", "package " + pkg + ";\n"
						+ "@sk.annotation.library.jam.annotations.Mapper\n"
						+ "public abstract class M {\n"
						+ methods
						+ "}\n")
				.source(pkg + ".Probe", "package " + pkg + ";\n"
						+ "public class Probe {\n"
						+ "  public static Object run() {\n"
						+ "    A a = new A(); a.setName(\"n\");\n"
						+ "    M m = new MJAMImpl();\n"
						+ "    B b = new B();\n"
						+ "    return m.toB(a).getName() + \":\" + (m.update(a, b) == b) + \":\" + b.getName();\n"
						+ "  }\n"
						+ "}\n")
				.compile();
	}
}
