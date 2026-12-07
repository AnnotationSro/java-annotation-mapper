package sk.annotation.library.jam.processor.utils;

import sk.annotation.library.jam.processor.utils.annotations.AnnotationValueExtractUtil;
import sk.annotation.library.jam.processor.utils.commons.StringUtils;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeKind;
import java.util.Map;

// Predicts Lombok accessors when JAM runs before Lombok and generated methods
abstract public class LombokUtil {
	private LombokUtil() {
	}

	private final static String lombokAnnotationDATA = "lombok.Data";
	private final static String lombokAnnotationVALUE = "lombok.Value";
	private final static String lombokAnnotationSetter = "lombok.Setter";
	private final static String lombokAnnotationGetter = "lombok.Getter";

	private static boolean isAccessLevelPublic(AnnotationValue value) {
		if (value == null) return false;
		String name = String.valueOf(value);

		if ("lombok.AccessLevel.PUBLIC".equals(name)) return true;
		if (name.toUpperCase().contains("PUBLIC")) return true;
		return false;
	}

	// null = annotation absent, otherwise whether it yields a public accessor
	private static Boolean findAccessorAnnotation(ProcessingEnvironment processingEnv, Element element, String annotation) {
		Map<String, AnnotationValue> s = AnnotationValueExtractUtil.getAnnotationValues(processingEnv, element, annotation);
		if (s == null) return null;
		return isAccessLevelPublic(s.get("value"));
	}

	private static boolean hasAnnotation(ProcessingEnvironment processingEnv, Element element, String annotation) {
		return AnnotationValueExtractUtil.getAnnotationValues(processingEnv, element, annotation) != null;
	}

	public static String findLombokPublicSetter(ProcessingEnvironment processingEnv, VariableElement field) {
		if (field == null) return null;
		if (field.getModifiers().contains(Modifier.FINAL)) return null;

		String methodName = "set" + StringUtils.capitalize(field.getSimpleName().toString());

		Boolean isPublic = findAccessorAnnotation(processingEnv, field, lombokAnnotationSetter);
		if (isPublic == null) isPublic = findAccessorAnnotation(processingEnv, field.getEnclosingElement(), lombokAnnotationSetter);
		if (isPublic != null) return isPublic ? methodName : null;

		if (hasAnnotation(processingEnv, field.getEnclosingElement(), lombokAnnotationDATA)) return methodName;

		return null;
	}

	public static String findLombokPublicGetter(ProcessingEnvironment processingEnv, VariableElement field) {
		if (field == null) return null;

		String prefix = field.asType().getKind() == TypeKind.BOOLEAN ? "is" : "get";
		String methodName = prefix + StringUtils.capitalize(field.getSimpleName().toString());

		Boolean isPublic = findAccessorAnnotation(processingEnv, field, lombokAnnotationGetter);
		if (isPublic == null) isPublic = findAccessorAnnotation(processingEnv, field.getEnclosingElement(), lombokAnnotationGetter);
		if (isPublic != null) return isPublic ? methodName : null;

		Element owner = field.getEnclosingElement();
		if (hasAnnotation(processingEnv, owner, lombokAnnotationDATA) || hasAnnotation(processingEnv, owner, lombokAnnotationVALUE)) {
			return methodName;
		}

		return null;
	}
}
