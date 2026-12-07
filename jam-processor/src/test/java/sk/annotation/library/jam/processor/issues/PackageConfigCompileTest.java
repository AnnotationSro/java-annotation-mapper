package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Package level {@code @MapperConfig}: on {@code package-info.java} or on a {@code @JamPackageConfig} class (Kotlin).
 * Priority: method &gt; class &gt; {@code @JamPackageConfig} &gt; {@code package-info.java} &gt; parent package.
 */
public class PackageConfigCompileTest {

	private static final String CONFIG = "@sk.annotation.library.jam.annotations.MapperConfig(\n"
			+ "    fieldMapping = @sk.annotation.library.jam.annotations.FieldMapping(s = \"a\", d = \"b\"))\n";

	@Test
	public void packageInfoConfigIsApplied() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = withMapper(compiler, "pkginfo")
					.source("pkginfo.package-info", CONFIG + "package pkginfo;\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("v", result.run("pkginfo.Probe"));
		}
	}

	@Test
	public void packageConfigClassIsApplied() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = withMapper(compiler, "pkgcls")
					.source("pkgcls.JamConfig", "package pkgcls;\n"
							+ "@sk.annotation.library.jam.annotations.JamPackageConfig\n"
							+ CONFIG
							+ "final class JamConfig {}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("v", result.run("pkgcls.Probe"));
		}
	}

	@Test
	public void packageConfigClassAppliesToSubPackages() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = withMapper(compiler, "pkgparent.sub")
					.source("pkgparent.JamConfig", "package pkgparent;\n"
							+ "@sk.annotation.library.jam.annotations.JamPackageConfig\n"
							+ CONFIG
							+ "final class JamConfig {}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("v", result.run("pkgparent.sub.Probe"));
		}
	}

	@Test
	public void packageConfigClassDoesNotApplyToOtherPackages() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = withMapper(compiler, "pkgother")
					.source("pkgsibling.JamConfig", "package pkgsibling;\n"
							+ "@sk.annotation.library.jam.annotations.JamPackageConfig\n"
							+ CONFIG
							+ "final class JamConfig {}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("null", result.run("pkgother.Probe"));
		}
	}

	@Test
	public void classConfigIsCombinedWithPackageConfigClass() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("pkgmix.S", "String a", "String x")
					.bean("pkgmix.D", "String b", "String y")
					.source("pkgmix.JamConfig", "package pkgmix;\n"
							+ "@sk.annotation.library.jam.annotations.JamPackageConfig\n"
							+ CONFIG
							+ "final class JamConfig {}\n")
					.source("pkgmix.M", "package pkgmix;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "@sk.annotation.library.jam.annotations.MapperConfig(\n"
							+ "    fieldMapping = @sk.annotation.library.jam.annotations.FieldMapping(s = \"x\", d = \"y\"))\n"
							+ "public interface M { D toD(S s); }\n")
					.source("pkgmix.Probe", "package pkgmix;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    S s = new S(); s.setA(\"v\"); s.setX(\"w\");\n"
							+ "    D d = new MJAMImpl().toD(s);\n"
							+ "    return d.getB() + \":\" + d.getY();\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("v:w", result.run("pkgmix.Probe"));
		}
	}

	// Both source orders: the stronger config must win regardless of field names
	@Test
	public void packageConfigClassOverridesPackageInfo() throws Exception {
		for (String[] names : new String[][]{{"a", "c"}, {"c", "a"}}) {
			String pkg = "pkgover" + names[0];
			try (JamTestCompiler compiler = new JamTestCompiler()) {
				JamTestCompiler.Result result = conflictBeans(compiler, pkg)
						.source(pkg + ".package-info", "@sk.annotation.library.jam.annotations.MapperConfig(\n"
								+ "    fieldMapping = @sk.annotation.library.jam.annotations.FieldMapping(s = \"" + names[1] + "\", d = \"b\"),\n"
								+ "    fieldIgnore = @sk.annotation.library.jam.annotations.FieldIgnore(\"x\"))\n"
								+ "package " + pkg + ";\n")
						.source(pkg + ".JamConfig", "package " + pkg + ";\n"
								+ "@sk.annotation.library.jam.annotations.JamPackageConfig\n"
								+ "@sk.annotation.library.jam.annotations.MapperConfig(\n"
								+ "    fieldMapping = @sk.annotation.library.jam.annotations.FieldMapping(s = \"" + names[0] + "\", d = \"b\"),\n"
								+ "    fieldIgnore = @sk.annotation.library.jam.annotations.FieldIgnore(value = \"x\",\n"
								+ "        ignored = sk.annotation.library.jam.annotations.enums.IgnoreType.DISABLED))\n"
								+ "final class JamConfig {}\n")
						.source(pkg + ".M", "package " + pkg + ";\n"
								+ "@sk.annotation.library.jam.annotations.Mapper\n"
								+ "public interface M { D toD(S s); }\n")
						.compile();

				assertTrue(result.success, result::describe);
				assertEquals(names[0] + ":x", result.run(pkg + ".Probe"), pkg);
			}
		}
	}

	@Test
	public void classConfigOverridesPackageConfigClassForSameDestination() throws Exception {
		for (String[] names : new String[][]{{"a", "c"}, {"c", "a"}}) {
			String pkg = "pkgcls" + names[0];
			try (JamTestCompiler compiler = new JamTestCompiler()) {
				JamTestCompiler.Result result = conflictBeans(compiler, pkg)
						.source(pkg + ".JamConfig", "package " + pkg + ";\n"
								+ "@sk.annotation.library.jam.annotations.JamPackageConfig\n"
								+ "@sk.annotation.library.jam.annotations.MapperConfig(\n"
								+ "    fieldMapping = @sk.annotation.library.jam.annotations.FieldMapping(s = \"" + names[1] + "\", d = \"b\"))\n"
								+ "final class JamConfig {}\n")
						.source(pkg + ".M", "package " + pkg + ";\n"
								+ "@sk.annotation.library.jam.annotations.Mapper\n"
								+ "@sk.annotation.library.jam.annotations.MapperConfig(\n"
								+ "    fieldMapping = @sk.annotation.library.jam.annotations.FieldMapping(s = \"" + names[0] + "\", d = \"b\"))\n"
								+ "public interface M { D toD(S s); }\n")
						.compile();

				assertTrue(result.success, result::describe);
				assertEquals(names[0] + ":x", result.run(pkg + ".Probe"), pkg);
			}
		}
	}

	// Probe returns "<source of b>:<x>"
	private static JamTestCompiler conflictBeans(JamTestCompiler compiler, String pkg) {
		return compiler
				.bean(pkg + ".S", "String a", "String c", "String x")
				.bean(pkg + ".D", "String b", "String x")
				.source(pkg + ".Probe", "package " + pkg + ";\n"
						+ "public class Probe {\n"
						+ "  public static Object run() {\n"
						+ "    S s = new S(); s.setA(\"a\"); s.setC(\"c\"); s.setX(\"x\");\n"
						+ "    D d = new MJAMImpl().toD(s);\n"
						+ "    return d.getB() + \":\" + d.getX();\n"
						+ "  }\n"
						+ "}\n");
	}

	private static JamTestCompiler withMapper(JamTestCompiler compiler, String pkg) {
		return compiler
				.bean(pkg + ".S", "String a")
				.bean(pkg + ".D", "String b")
				.source(pkg + ".M", "package " + pkg + ";\n"
						+ "@sk.annotation.library.jam.annotations.Mapper\n"
						+ "public interface M { D toD(S s); }\n")
				.source(pkg + ".Probe", "package " + pkg + ";\n"
						+ "public class Probe {\n"
						+ "  public static Object run() {\n"
						+ "    S s = new S(); s.setA(\"v\");\n"
						+ "    return String.valueOf(new MJAMImpl().toD(s).getB());\n"
						+ "  }\n"
						+ "}\n");
	}
}
