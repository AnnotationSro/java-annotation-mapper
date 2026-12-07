package sk.annotation.library.jam.processor.sourcewriter;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Class member (helper method, field) generated into the mapper only when some generated code calls it.
 * Members with the same key are written once.
 */
public class GeneratedMember {
	private final String key;
	private final String name;
	private final String source;
	private final List<GeneratedMember> dependencies;

	/** @param name name used to call the member */
	public GeneratedMember(String key, String name, String source, GeneratedMember... dependencies) {
		this.key = Objects.requireNonNull(key);
		this.name = Objects.requireNonNull(name);
		this.source = Objects.requireNonNull(source);
		this.dependencies = Collections.unmodifiableList(Arrays.asList(dependencies));
	}

	/** {@code protected} method with a single {@code value} parameter, like other generated methods; null input returns null. */
	public static GeneratedMember nullSafeMethod(String returnType, String name, String paramType, String body, GeneratedMember... dependencies) {
		String source = "protected " + returnType + " " + name + "(" + paramType + " value) {"
				+ "\n\tif (value == null) return null;"
				+ "\n\t" + body.replace("\n", "\n\t")
				+ "\n}";
		return new GeneratedMember(name + "(" + paramType + ")", name, source, dependencies);
	}

	public String getKey() {
		return key;
	}

	public String getName() {
		return name;
	}

	/** Call of a single-parameter method. */
	public String call(String argument) {
		return name + "(" + argument + ")";
	}

	public String getSource() {
		return source;
	}

	public List<GeneratedMember> getDependencies() {
		return dependencies;
	}
}
