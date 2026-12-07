package sk.annotation.library.jam.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a class whose {@link MapperConfig} applies to its whole package (and sub-packages), like {@link MapperConfig}
 * on {@code package-info.java}, which it overrides. Intended for Kotlin, which cannot annotate packages:
 * <pre>
 * &#64;JamPackageConfig
 * &#64;MapperConfig(fieldMapping = [FieldMapping(s = ["a"], d = ["b"])])
 * object JamConfig
 * </pre>
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.TYPE})
public @interface JamPackageConfig {
}
