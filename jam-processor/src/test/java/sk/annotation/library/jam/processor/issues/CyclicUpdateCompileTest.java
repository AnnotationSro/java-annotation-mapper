package sk.annotation.library.jam.processor.issues;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cyclic-mapping check of update methods: a passed-in target has to be checked too.
 */
public class CyclicUpdateCompileTest {

	@Test
	public void cyclicGraphIsUpdatedLikeCreated() throws Exception {
		try (JamTestCompiler compiler = new JamTestCompiler()) {
			JamTestCompiler.Result result = compiler
					.bean("cycupd.Node", "String name", "Node parent")
					.bean("cycupd.NodeDTO", "String name", "NodeDTO parent")
					.source("cycupd.M", "package cycupd;\n"
							+ "@sk.annotation.library.jam.annotations.Mapper\n"
							+ "public interface M {\n"
							+ "  NodeDTO toDTO(Node in);\n"
							+ "  NodeDTO update(Node in, @sk.annotation.library.jam.annotations.Return NodeDTO out);\n"
							+ "}\n")
					.source("cycupd.Probe", "package cycupd;\n"
							+ "public class Probe {\n"
							+ "  public static Object run() {\n"
							+ "    Node node = new Node(); node.setName(\"root\"); node.setParent(node);\n"
							+ "    M m = new MJAMImpl();\n"
							+ "    NodeDTO created = m.toDTO(node);\n"
							+ "    NodeDTO target = new NodeDTO(); target.setParent(target);\n"
							+ "    try {\n"
							+ "      NodeDTO updated = m.update(node, target);\n"
							+ "      return (created.getParent() == created) + \":\" + (updated == target) + \":\" + (target.getParent() == target) + \":\" + target.getName();\n"
							+ "    } catch (StackOverflowError e) {\n"
							+ "      return \"StackOverflowError\";\n"
							+ "    }\n"
							+ "  }\n"
							+ "}\n")
					.compile();

			assertTrue(result.success, result::describe);
			assertEquals("true:true:true:root", result.run("cycupd.Probe"));
			assertTrue(result.generatedSource("cycupd.MJAMImpl").contains("else if (cacheValue.isRegistered(out)) {"), result::describe);
		}
	}
}
