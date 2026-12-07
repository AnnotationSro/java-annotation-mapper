package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Collections whose element type comes only from a superclass, and concrete collections without a capacity constructor.
 */
public class ExtendedCollectionsCompileTest {

    @Test
    public void collectionSubclassWithoutTypeParameters() throws Exception {
        try (JamTestCompiler compiler = new JamTestCompiler()) {
            JamTestCompiler.Result result = compiler
                    .bean("extendedlist.AnyObject", "String v")
                    .source("extendedlist.ExtendedList", "package extendedlist;\n"
                            + "public class ExtendedList extends java.util.LinkedList<AnyObject> {}\n")
                    .source("extendedlist.CloneMapper", "package extendedlist;\n"
                            + "@sk.annotation.library.jam.annotations.Mapper\n"
                            + "public interface CloneMapper {\n"
                            + "  ExtendedList clone(ExtendedList in);\n"
                            + "}\n")
                    .source("extendedlist.Probe", "package extendedlist;\n"
                            + "public class Probe {\n"
                            + "  public static Object run() {\n"
                            + "    ExtendedList in = new ExtendedList();\n"
                            + "    AnyObject o = new AnyObject(); o.setV(\"x\"); in.add(o);\n"
                            + "    ExtendedList out = new CloneMapperJAMImpl().clone(in);\n"
                            + "    return out.getClass().getSimpleName() + \":\" + out.size() + \":\" + out.get(0).getV();\n"
                            + "  }\n"
                            + "}\n")
                    .compile();

            assertTrue(result.success, result::describe);
            assertEquals("ExtendedList:1:x", result.run("extendedlist.Probe"));
        }
    }

    @Test
    public void concreteCollectionWithoutCapacityConstructor() throws Exception {
        try (JamTestCompiler compiler = new JamTestCompiler()) {
            JamTestCompiler.Result result = compiler
                    .bean("concretecollections.AnyObject", "String v")
                    .source("concretecollections.CloneMapper", "package concretecollections;\n"
                            + "import java.util.*;\n"
                            + "@sk.annotation.library.jam.annotations.Mapper\n"
                            + "public interface CloneMapper {\n"
                            + "  LinkedList<AnyObject> cloneLinked(LinkedList<AnyObject> in);\n"
                            + "  TreeSet<String> cloneTree(TreeSet<String> in);\n"
                            + "}\n")
                    .source("concretecollections.Probe", "package concretecollections;\n"
                            + "import java.util.*;\n"
                            + "public class Probe {\n"
                            + "  public static Object run() {\n"
                            + "    LinkedList<AnyObject> in = new LinkedList<>();\n"
                            + "    AnyObject o = new AnyObject(); o.setV(\"x\"); in.add(o);\n"
                            + "    CloneMapper m = new CloneMapperJAMImpl();\n"
                            + "    return m.cloneLinked(in).get(0).getV() + \":\" + m.cloneTree(new TreeSet<>(Arrays.asList(\"b\", \"a\")));\n"
                            + "  }\n"
                            + "}\n")
                    .compile();

            assertTrue(result.success, result::describe);
            assertEquals("x:[a, b]", result.run("concretecollections.Probe"));
        }
    }
}
