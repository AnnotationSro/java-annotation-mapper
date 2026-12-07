package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import javax.tools.Diagnostic;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code @InstanceFactory} provides the destination instance, fields are copied afterwards.
 */
public class InstanceFactoryCompileTest {

	private static final String ENTITY = "package %s;\n"
			+ "public class ObjEntity {\n"
			+ "  public boolean loaded;\n"
			+ "  private Long id; private String name;\n"
			+ "  public Long getId() { return id; } public void setId(Long v) { id = v; }\n"
			+ "  public String getName() { return name; } public void setName(String v) { name = v; }\n"
			+ "}\n";

	private static final String FACTORY_BODY = "{\n"
			+ "    if (dto == null || dto.getId() == null) return null;\n"
			+ "    ObjEntity e = new ObjEntity(); e.loaded = true; return e;\n"
			+ "  }\n";

	private static JamTestCompiler.Result compile(JamTestCompiler compiler, String pkg, String mapperBody, String probeBody) throws Exception {
		return compiler
				.bean(pkg + ".ObjDTO", "Long id", "String name")
				.source(pkg + ".ObjEntity", String.format(ENTITY, pkg))
				.source(pkg + ".M", "package " + pkg + ";\n"
						+ "import sk.annotation.library.jam.annotations.*;\n"
						+ "@Mapper\n"
						+ "public abstract class M {\n"
						+ mapperBody
						+ "}\n")
				.source(pkg + ".Probe", "package " + pkg + ";\n"
						+ "public class Probe {\n"
						+ "  static ObjDTO dto(Long id, String name) { ObjDTO d = new ObjDTO(); d.setId(id); d.setName(name); return d; }\n"
						+ "  static String show(ObjEntity e) { return e.loaded + \":\" + e.getName(); }\n"
						+ "  public static Object run() {\n"
						+ "    M m = new MJAMImpl();\n"
						+ probeBody
						+ "  }\n"
						+ "}\n")
				.compile();
	}

	@Test
	public void factoryProvidesInstanceAndFieldsAreCopied() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compile(compiler, "factory",
					"  public abstract ObjEntity toDbEntity(ObjDTO dto);\n"
							+ "  @InstanceFactory\n"
							+ "  protected ObjEntity createOrFindEntityById(ObjDTO dto) " + FACTORY_BODY,
					"    return show(m.toDbEntity(dto(1L, \"a\"))) + \"|\" + show(m.toDbEntity(dto(null, \"b\")));\n");

			assertTrue(result.success, result::describe);
			assertEquals("true:a|false:b", result.run("factory.Probe"));
		}
	}

	// Backward compatibility: without the annotation the method is a converter doing the whole mapping
	@Test
	public void methodWithoutAnnotationStaysConverter() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compile(compiler, "converter",
					"  public abstract ObjEntity toDbEntity(ObjDTO dto);\n"
							+ "  protected ObjEntity createOrFindEntityById(ObjDTO dto) " + FACTORY_BODY,
					"    return show(m.toDbEntity(dto(1L, \"a\")));\n");

			assertTrue(result.success, result::describe);
			assertEquals("true:null", result.run("converter.Probe"));
		}
	}

	@Test
	public void passedDestinationIsUpdatedWithoutCallingFactory() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compile(compiler, "update",
					"  public abstract ObjEntity update(ObjDTO dto, @Return ObjEntity out);\n"
							+ "  @InstanceFactory\n"
							+ "  protected ObjEntity createOrFindEntityById(ObjDTO dto) " + FACTORY_BODY,
					"    ObjEntity existing = new ObjEntity();\n"
							+ "    ObjEntity updated = m.update(dto(1L, \"a\"), existing);\n"
							+ "    return (updated == existing) + \":\" + show(updated) + \"|\" + show(m.update(dto(1L, \"b\"), null));\n");

			assertTrue(result.success, result::describe);
			assertEquals("true:false:a|true:b", result.run("update.Probe"));
		}
	}

	// Typical use: the instance comes from a repository / EntityManager held by the mapper
	@Test
	public void factoryOfInjectedServiceIsUsed() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			compiler.source("service.EntityLoader", "package service;\n"
					+ "public class EntityLoader {\n"
					+ "  @sk.annotation.library.jam.annotations.InstanceFactory\n"
					+ "  public ObjEntity find(ObjDTO dto) " + FACTORY_BODY
					+ "}\n");
			JamTestCompiler.Result result = compile(compiler, "service",
					"  protected EntityLoader loader = new EntityLoader();\n"
							+ "  public abstract ObjEntity toDbEntity(ObjDTO dto);\n",
					"    return show(m.toDbEntity(dto(1L, \"a\"))) + \"|\" + show(m.toDbEntity(dto(null, \"b\")));\n");

			assertTrue(result.success, result::describe);
			assertEquals("true:a|false:b", result.run("service.Probe"));
		}
	}

	@Test
	public void invalidFactoryIsReportedOnMethod() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compile(compiler, "invalid",
					"  public abstract ObjEntity toDbEntity(ObjDTO dto);\n"
							+ "  @InstanceFactory\n"
							+ "  protected ObjEntity twoSources(ObjDTO a, ObjDTO b) { return null; }\n",
					"    return null;\n");

			assertFalse(result.success, result::describe);
			assertTrue(result.diagnostics(Diagnostic.Kind.ERROR).stream()
					.anyMatch(d -> d.getMessage(Locale.ENGLISH).contains("@InstanceFactory")), result::describe);
		}
	}
}
