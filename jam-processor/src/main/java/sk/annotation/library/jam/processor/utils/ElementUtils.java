package sk.annotation.library.jam.processor.utils;

import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.processor.data.confwrappers.FieldValueAccessData;
import sk.annotation.library.jam.processor.data.mapi.MethodApiFullSyntax;
import sk.annotation.library.jam.processor.utils.commons.StringUtils;
import sk.annotation.library.jam.utils.MapperUtil;

import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.*;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.util.ElementFilter;
import javax.tools.Diagnostic;
import java.lang.annotation.Annotation;
import java.util.*;
import java.util.function.Function;

abstract public class ElementUtils {

    static private final Map<TypeMirror, Map<String, FieldValueAccessData>> cachedValues = new HashMap<>();

    static public Element findRootElementByQualifiedName(RoundEnvironment roundEnv, String fullName) {
        for (Element element : roundEnv.getRootElements()) {
            String name = ElementUtils.getQualifiedName(element);
            if (Objects.equals(name, fullName)) {
                return element;
            }
        }
        return null;
    }

    static public String getQualifiedName(Element element) {
        if (element == null) return null;

        if (element instanceof QualifiedNameable) {
            QualifiedNameable typeElement = (QualifiedNameable) element;
            return typeElement.getQualifiedName() + "";
        }

//		if (element instanceof TypeElement) {
//			TypeElement typeElement = (TypeElement) element;
//			return typeElement.getQualifiedName() + "";
//		}
//
//		if (element instanceof Symbol) {
//			Symbol symbol = (Symbol) element;
//			return symbol.getQualifiedName() + "";
//		}
//
        return null;
    }
//	static public <T extends Annotation> List<T> findAllAnnotationsInStructure(ProcessingEnvironment processingEnv, Element element, Class<T> annotationType) {
//		return findAllElementsWithAnnotationsInStructure(processingEnv, element, annotationType).stream().map(e -> e.getAnnotation(annotationType)).collect(Collectors.toList());
//	}

// Working, but not important now
//	static public TypeElement findTopElementType(ProcessingEnvironment processingEnv, Element element) {
//		if (element == null) return null;
//		if (element.asType() == null) return null;
//		if (element.getKind() == ElementKind.PACKAGE) return null;
//		if (!(element instanceof TypeElement)) return null;
//
//		TypeElement typeElement = (TypeElement) element;
//		if (!typeElement.getNestingKind().isNested()) return typeElement;
//
//		return findTopElementType(processingEnv, element.getEnclosingElement());
//	}

    static public Element findParentElement(ProcessingEnvironment processingEnv, Element element) {
        if (element == null) return null;
        if (element.asType() == null) return null;
        if (element.getKind() == ElementKind.PACKAGE) {
            String pckName = element.toString();
            int dot = pckName.lastIndexOf(".");
            if (dot < 0) {
                return null;
            }
            String pckParentName = pckName.substring(0, dot);
            PackageElement parentPackage = processingEnv.getElementUtils().getPackageElement(pckParentName);
            if (parentPackage != null) {
                return parentPackage;
            }

            PackageElement parentPackage2 = JdkPackageUtils.getPackageElement(processingEnv, pckParentName);
            if (parentPackage2 != null) {
                return parentPackage2;
            }
        }
        return element.getEnclosingElement();
    }

    //	static public <T extends Annotation> List<Element> findAllElementsWithAnnotationsInStructure(ProcessingEnvironment processingEnv, Element element, Class<T> annotationType) {
//		return findAllElementsWithAnnotationsInStructure(processingEnv, element, e ->
//			e !=null && e.getAnnotation(annotationType)!=null
//		);
//	}
    static public <T extends Annotation> List<Element> findAllElementsWithAnnotationsInStructure(ProcessingEnvironment processingEnv, Element element, Function<Element, Boolean> accept) {
        List<Element> ret = new LinkedList<>();

        // Scan owner class and packages ...
        for (
                Element parentElement = element;
                parentElement != null;
                parentElement = findParentElement(processingEnv, parentElement)
        ) {
            if (accept.apply(parentElement)) ret.add(element);
        }

        return ret;
    }

    //	static public boolean hasDefaultConstructor(ProcessingEnvironment processingEnv, String fullClassName) {
//		TypeElement typeElementMapper = processingEnv.getElementUtils().getTypeElement(fullClassName);
//		if (typeElementMapper == null) return false;
//
//		List<? extends Element> allElements = typeElementMapper.getEnclosedElements();
//		for (ExecutableElement el : ElementFilter.constructorsIn(allElements)) {
//			if (el.getParameters().isEmpty()) return true;
//		}
//
//		return false;
//	}
    static public String findGeneratedMapperClass(ProcessingEnvironment processingEnv, String fullClassName) {
        TypeElement typeElementMapper = processingEnv.getElementUtils().getTypeElement(fullClassName);
        if (typeElementMapper == null) return null;

        if (typeElementMapper.getAnnotation(Mapper.class) != null)
            return fullClassName + MapperUtil.constPostFixClassName;

        // Its neccessary to find all methods and their annotations yet
        List<? extends Element> allElements = typeElementMapper.getEnclosedElements();
        for (ExecutableElement el : ElementFilter.constructorsIn(allElements)) {
            if (el.getAnnotation(Mapper.class) == null) continue;

            return fullClassName + MapperUtil.constPostFixClassName;
        }

        return null;
    }

    public static List<? extends Element> findAllAcceptedMember(ProcessingEnvironment processingEnv, TypeElement element) {
        // not cached statically: Elements belong to one javac run and the processor may outlive it (IDE, daemons)
        TypeElement objectElement = processingEnv.getElementUtils().getTypeElement(Object.class.getName());
        Set<Element> exclusions = new HashSet<>(ElementFilter.methodsIn(objectElement.getEnclosedElements()));

        List<Element> allAcceptedMembers = new LinkedList<>();
        addAcceptedMembers(processingEnv, allAcceptedMembers, element, exclusions);
        return allAcceptedMembers;
    }

    private static void addAcceptedMembers(ProcessingEnvironment processingEnv, List<Element> allAcceptedMembers, TypeElement element, Set<Element> exclusions) {
        if (element == null) return;

        List<? extends Element> allMembers = processingEnv.getElementUtils().getAllMembers(element);
        for (Element member : allMembers) {
            if (exclusions.contains(member)) continue;
            allAcceptedMembers.add(member);
        }

        if (TypeUtils.isDeclaredKind(element.getSuperclass())) {
            DeclaredType superClass = (DeclaredType) element.getSuperclass();
            if (TypeUtils.isSame(processingEnv, superClass, TypeUtils.convertToTypeMirror(processingEnv, Object.class))) {
                return;
            }
            if (Object.class.getCanonicalName().equals(superClass.toString())) {
                return;
            }

            addAcceptedMembers(processingEnv, allAcceptedMembers, (TypeElement) (superClass).asElement(), exclusions);
        }
    }

    public static boolean hasDefaultConstructor(ProcessingEnvironment processingEnv, TypeMirror typeFrom) {
        return hasDefaultConstructor(processingEnv, typeFrom, true);
    }

    /** @param reportMissing false when the caller reports a missing constructor itself */
    public static boolean hasDefaultConstructor(ProcessingEnvironment processingEnv, TypeMirror typeFrom, boolean reportMissing) {
        try {
            if (TypeUtils.isArrayType(processingEnv, typeFrom)) return true;

            TypeMirror typeFromConstructor = TypeUtils._resolveConstructorType(processingEnv, typeFrom);
            if (TypeUtils.isDeclaredKind(typeFromConstructor)) {
                return hasDefaultConstructor_forElement(processingEnv, ((DeclaredType) typeFromConstructor).asElement(), reportMissing);
            }

            // A type variable is instantiated via its bound, see AbstractMethodSourceInfo.writeConstructor
            if (TypeUtils.isTypeVariableKind(typeFromConstructor)) return false;

            if (reportMissing) processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, "Cannot find default constructor for type: " + typeFromConstructor + "  (typeMirror.class=" + typeFrom.getClass() + ")", null);
        } catch (Exception e) {
            new RuntimeException("Cannot find default constructor for type: " + typeFrom, e).printStackTrace();
        }
        return false;
    }

    /** Class bound of a type variable ({@code T extends Dto -> Dto}); null for an unbounded, intersection or other bound. */
    public static TypeElement findClassBound(TypeMirror type) {
        Set<TypeMirror> visited = new HashSet<>();
        while (TypeUtils.isTypeVariableKind(type) && visited.add(type)) {
            type = ((TypeVariable) type).getUpperBound();
        }
        if (type == null || type.getKind() != TypeKind.DECLARED) return null;
        TypeElement element = (TypeElement) ((DeclaredType) type).asElement();
        if (Object.class.getCanonicalName().contentEquals(element.getQualifiedName())) return null;
        return element;
    }

    // e.g. LinkedList, TreeSet have no (int) capacity constructor
    public static boolean hasPublicCapacityConstructor(ProcessingEnvironment processingEnv, TypeMirror type) {
        TypeMirror constructorType = TypeUtils._resolveConstructorType(processingEnv, type);
        if (!TypeUtils.isDeclaredKind(constructorType)) return false;
        for (ExecutableElement constructor : ElementFilter.constructorsIn(((DeclaredType) constructorType).asElement().getEnclosedElements())) {
            if (!constructor.getModifiers().contains(Modifier.PUBLIC)) continue;
            List<? extends VariableElement> params = constructor.getParameters();
            if (params.size() == 1 && params.get(0).asType().getKind() == TypeKind.INT) return true;
        }
        return false;
    }

    // Public no-arg constructor of an instantiable class (not abstract, not an inner class)
    private static boolean hasDefaultConstructor_forElement(ProcessingEnvironment processingEnv, Element typeAsElement, boolean reportMissing) {
        try {
            if (typeAsElement instanceof TypeElement && isInstantiableClass((TypeElement) typeAsElement)) {
                List<? extends Element> allMembers = ElementUtils.findAllAcceptedMember(processingEnv, (TypeElement) typeAsElement);
                for (Element member : allMembers) {
                    if (member.getKind() == ElementKind.CONSTRUCTOR && member.getModifiers().contains(Modifier.PUBLIC)
                            && ((ExecutableElement) member).getParameters().isEmpty()) {
                        return true;
                    }
                }
            }

            if (reportMissing) processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, "Cannot find default constructor for type: " + typeAsElement, null);
        } catch (Exception e) {
            //warninr
            new RuntimeException("Cannot find default constructor for type: " + typeAsElement, e).printStackTrace();
        }
        return false;
    }

    private static boolean isInstantiableClass(TypeElement element) {
        if (element.getKind() != ElementKind.CLASS || element.getModifiers().contains(Modifier.ABSTRACT)) return false;
        return !element.getNestingKind().isNested() || element.getModifiers().contains(Modifier.STATIC);
    }

    public static Map<String, FieldValueAccessData> findAllAccesableFields(ProcessingEnvironment processingEnv, TypeMirror typeFrom) {
        if (typeFrom == null || typeFrom.getKind().isPrimitive()) {
            return Collections.emptyMap();
        }

        if (TypeUtils.isTypeVariableKind(typeFrom)) {
            return findAllAccesableFields(processingEnv, ((TypeVariable) typeFrom).getUpperBound());
        }

        if (!TypeUtils.isDeclaredKind(typeFrom)) {
            return Collections.emptyMap();
        }

        return cachedValues.computeIfAbsent(typeFrom, (aaa) -> {
            List<? extends Element> allMembers = ElementUtils.findAllAcceptedMember(processingEnv, (TypeElement) ((DeclaredType) typeFrom).asElement());
            Map<String, FieldValueAccessData> ret = new HashMap<>();

            for (Element member : allMembers) {
                String name = member.getSimpleName().toString();
                if (member.getModifiers().contains(Modifier.STATIC)) continue;

                if (member instanceof VariableElement) {
                    ret.computeIfAbsent(name, FieldValueAccessData::new).setField(processingEnv, typeFrom, (VariableElement) member);
                    continue;
                }

                if (member instanceof ExecutableElement) {
                    ExecutableElement method = (ExecutableElement) member;

                    // Check SETTER
                    if (StringUtils.startsWith(name, "set")) {
                        MethodApiFullSyntax methodSyntax = MethodApiFullSyntax.analyze(processingEnv, typeFrom, method);
                        if (methodSyntax == null || !methodSyntax.getErrorsMapping().isEmpty()) {
                            // Ignore bad API
                            processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, methodSyntax.getErrorsMapping().toString(), method);
                            continue;
                        }
                        if (methodSyntax.getParams().size() != 1) continue;
                        if (methodSyntax.getReturnType() != null) continue;

                        name = StringUtils.uncapitalize(name.substring(3));
                        ret.computeIfAbsent(name, FieldValueAccessData::new).setSetter(processingEnv, typeFrom, method);

                        continue;
                    }

                    // Check GETTER
                    String getterForField = null;
                    if (StringUtils.startsWith(name, "get")) {
                        getterForField = StringUtils.uncapitalize(name.substring(3));
                    } else if (StringUtils.startsWith(name, "is")) {
                        getterForField = StringUtils.uncapitalize(name.substring(2));
                    }

                    if (getterForField != null) {
                        MethodApiFullSyntax methodSyntax = MethodApiFullSyntax.analyze(processingEnv, typeFrom, method);
                        if (methodSyntax == null) {
                            // Ignore bad API
                            processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, "MethodSyntax is unknown ???", method);
                            continue;
                        } else if (!methodSyntax.getErrorsMapping().isEmpty()) {
                            // Ignore bad API
                            processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, methodSyntax.getErrorsMapping().toString(), method);
                            continue;
                        }
                        if (methodSyntax.getParams().size() != 0) continue;
                        if (methodSyntax.getReturnType() == null) continue;

                        ret.computeIfAbsent(getterForField, FieldValueAccessData::new).setGetter(processingEnv, typeFrom, method);

                        continue;
                    }
                }

            }

            removeBooleanIsFields(ret);
            return ret;
        });
    }

    // Kotlin 'var isActive' and Lombok 'boolean isActive' expose isActive()/setActive(): property 'active', not a field 'isActive'
    private static void removeBooleanIsFields(Map<String, FieldValueAccessData> fields) {
        fields.entrySet().removeIf(e -> {
            String name = e.getKey();
            FieldValueAccessData data = e.getValue();
            if (name.length() < 3 || !name.startsWith("is") || !Character.isUpperCase(name.charAt(2))) return false;
            if (data.getGetter() != null || data.getSetter() != null || data.isReadable() || data.isWritable()) return false;

            FieldValueAccessData property = fields.get(StringUtils.uncapitalize(name.substring(2)));
            return property != null && property.getField() == null && (property.getGetter() != null || property.getSetter() != null);
        });
    }
}
