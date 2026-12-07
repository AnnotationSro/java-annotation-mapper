package sk.annotation.library.jam.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a mapper method which only provides the destination instance (e.g. loads an entity by id); fields are then
 * copied by the generated code. If it returns {@code null}, a new instance is created. It is not called when the
 * destination is passed in (e.g. {@link Return}).
 * <p>
 * Accepted signatures: {@code Dst create(Src source)} or {@code Dst create()}, optionally with {@link Context} params.
 * Without this annotation, a method {@code Dst m(Src)} is a converter that maps the whole object itself.
 */
@Retention(RetentionPolicy.CLASS)
@Target({ElementType.METHOD})
public @interface InstanceFactory {
}
