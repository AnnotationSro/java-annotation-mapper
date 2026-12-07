package sk.annotation.library.jam.processor.utils;

import sk.annotation.library.jam.processor.data.TypeInfo;
import sk.annotation.library.jam.processor.data.TypeWithVariableInfo;
import sk.annotation.library.jam.processor.data.mapi.MethodApiFullSyntax;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ConcurrentNavigableMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.stream.Collectors;

abstract public class TypeUtils {
    static private String resolveConstructorName(String intName) {
        if (Iterable.class.getCanonicalName().equals(intName)) return ArrayList.class.getCanonicalName();
        else if (Collection.class.getCanonicalName().equals(intName)) return ArrayList.class.getCanonicalName();
        else if (List.class.getCanonicalName().equals(intName)) return ArrayList.class.getCanonicalName();
        else if (Set.class.getCanonicalName().equals(intName)) return LinkedHashSet.class.getCanonicalName();
        else if (SortedSet.class.getCanonicalName().equals(intName)) return TreeSet.class.getCanonicalName();
        else if (NavigableSet.class.getCanonicalName().equals(intName)) return TreeSet.class.getCanonicalName();
        else if (Map.class.getCanonicalName().equals(intName)) return LinkedHashMap.class.getCanonicalName();
        else if (SortedMap.class.getCanonicalName().equals(intName)) return TreeMap.class.getCanonicalName();
        else if (NavigableMap.class.getCanonicalName().equals(intName)) return TreeMap.class.getCanonicalName();
        else if (ConcurrentMap.class.getCanonicalName().equals(intName))
            return ConcurrentHashMap.class.getCanonicalName();
        else if (ConcurrentNavigableMap.class.getCanonicalName().equals(intName))
            return ConcurrentSkipListMap.class.getCanonicalName();

        return null;
    }

    /**
     * Like {@link TypeMirror#toString()} but without type-use annotations, which javac attaches to types read
     * from bytecode with -XDaddTypeAnnotationsToSymbol=true (default on JDK 22+).
     */
    static public String toSourceName(TypeMirror type) {
        switch (type.getKind()) {
            case DECLARED:
                DeclaredType declaredType = (DeclaredType) type;
                TypeMirror enclosingType = declaredType.getEnclosingType();
                StringBuilder sb = new StringBuilder();
                // inner class of a parameterized type: javac prints Outer<T>.Inner
                if (enclosingType.getKind() == TypeKind.DECLARED && !((DeclaredType) enclosingType).getTypeArguments().isEmpty()) {
                    sb.append(toSourceName(enclosingType)).append('.').append(declaredType.asElement().getSimpleName());
                } else {
                    sb.append(((TypeElement) declaredType.asElement()).getQualifiedName());
                }
                List<? extends TypeMirror> typeArguments = declaredType.getTypeArguments();
                if (!typeArguments.isEmpty()) {
                    sb.append('<');
                    for (int i = 0; i < typeArguments.size(); i++) {
                        if (i > 0) sb.append(',');
                        sb.append(toSourceName(typeArguments.get(i)));
                    }
                    sb.append('>');
                }
                return sb.toString();
            case ARRAY:
                return toSourceName(((ArrayType) type).getComponentType()) + "[]";
            case WILDCARD:
                WildcardType wildcardType = (WildcardType) type;
                if (wildcardType.getExtendsBound() != null) return "? extends " + toSourceName(wildcardType.getExtendsBound());
                if (wildcardType.getSuperBound() != null) return "? super " + toSourceName(wildcardType.getSuperBound());
                return "?";
            case TYPEVAR:
                return ((TypeVariable) type).asElement().getSimpleName().toString();
            default:
                if (type.getKind().isPrimitive()) return type.getKind().name().toLowerCase(Locale.ROOT);
                return type.toString();
        }
    }

    static public TypeInfo resolveConstructorType(ProcessingEnvironment processingEnv, TypeInfo type) {
        return new TypeInfo(_resolveConstructorType(processingEnv, type.getType(processingEnv)));
    }

    static public TypeMirror _resolveConstructorType(ProcessingEnvironment processingEnv, TypeMirror type) {
        // List|Collection -> LinkedList or ArrayList
        if (type == null) return type;
        if (isArrayType(processingEnv, type)) {
            ArrayType arrayType = (ArrayType) type;
            return arrayType.getComponentType();
        }

        if (isDeclaredKind(type)) {
            DeclaredType tp = (DeclaredType) type;
            String implName = resolveConstructorName(tp.asElement().toString());
            if (implName == null) return type;

            TypeElement typeElement = processingEnv.getElementUtils().getTypeElement(implName);
            List<? extends TypeMirror> typeArguments = tp.getTypeArguments();
            if (typeArguments != null && !typeArguments.isEmpty()) {
                return processingEnv.getTypeUtils().getDeclaredType(typeElement, typeArguments.toArray(new TypeMirror[0]));
            }

            return typeElement.asType();
        }

        if (isWildcardKind(type)) {
            return _resolveConstructorType(processingEnv, unwrapWildCardType(type));
        }

        String newType = resolveConstructorName(toSourceName(type));
        if (newType == null) return type;
        return processingEnv.getElementUtils().getTypeElement(newType).asType();
    }


    static public String getClassSimpleName(TypeMirror type) {
        if (isDeclaredKind(type)) {
            return ((DeclaredType) type).asElement().getSimpleName().toString();
        }
        if (type instanceof Element) {
            return ((Element) type).getSimpleName().toString();
        }
//        if (type instanceof Type.ClassType) {
//            Type.ClassType tp = (Type.ClassType) type;
//            return tp.tsym.getSimpleName().toString();
//        }
//        if (type instanceof Symbol.TypeSymbol) {
//            Symbol.TypeSymbol tp = (Symbol.TypeSymbol) type;
//            return tp.getSimpleName().toString();
//        }
        return "";
    }

    static public TypeMirror getBaseTypeWithoutParametrizedFields(TypeMirror type) {
        if (isDeclaredKind(type)) {
            return ((DeclaredType) type).asElement().asType();
        }
        if (type instanceof Element) {
            return ((Element) type).asType();
        }
//
//        if (type instanceof Type.ClassType) {
//            Type.ClassType tp = (Type.ClassType) type;
//            return tp.tsym.asType();
//        }
//        if (type instanceof Symbol.TypeSymbol) {
//            Symbol.TypeSymbol tp = (Symbol.TypeSymbol) type;
//            return tp.asType();
//        }
        type = unwrapWildCardType(type);
//        if (type instanceof Type) return (Type) type;
        return type;
    }

    // JDK 8 javac: a type with a type-use annotation implements every type interface, so test the kind, not instanceof
    public static boolean isDeclaredKind(Object type) {
        return type instanceof TypeMirror && (((TypeMirror) type).getKind() == TypeKind.DECLARED || ((TypeMirror) type).getKind() == TypeKind.ERROR);
    }

    public static boolean isTypeVariableKind(TypeMirror type) {
        return type != null && type.getKind() == TypeKind.TYPEVAR;
    }

    public static boolean isArrayKind(TypeMirror type) {
        return type != null && type.getKind() == TypeKind.ARRAY;
    }

    public static boolean isWildcardKind(TypeMirror type) {
        return type != null && type.getKind() == TypeKind.WILDCARD;
    }

    // A generated destination has to be writable: List<? extends B> -> List<B> (Kotlin setters use wildcards)
    static public TypeMirror withoutWildcardArguments(ProcessingEnvironment processingEnv, TypeMirror type) {
        if (!isDeclaredKind(type) || type.getKind() != TypeKind.DECLARED) return type;
        DeclaredType declaredType = (DeclaredType) type;
        List<? extends TypeMirror> args = declaredType.getTypeArguments();
        if (args.isEmpty() || declaredType.getEnclosingType().getKind() != TypeKind.NONE) return type;

        TypeMirror[] newArgs = new TypeMirror[args.size()];
        boolean changed = false;
        for (int i = 0; i < args.size(); i++) {
            TypeMirror arg = args.get(i);
            if (isWildcardKind(arg) && ((javax.lang.model.type.WildcardType) arg).getExtendsBound() != null) {
                arg = ((javax.lang.model.type.WildcardType) arg).getExtendsBound();
            }
            newArgs[i] = withoutWildcardArguments(processingEnv, arg);
            changed |= newArgs[i] != args.get(i);
        }
        if (!changed) return type;
        return processingEnv.getTypeUtils().getDeclaredType((TypeElement) declaredType.asElement(), newArgs);
    }

    static public TypeMirror unwrapWildCardType(TypeMirror type) {
        if (isWildcardKind(type)) {
            javax.lang.model.type.WildcardType tp = (javax.lang.model.type.WildcardType) type;
            TypeMirror type2 = tp.getExtendsBound();
            if (type2 == null) type2 = tp.getSuperBound();
            return type2;
        }
        return type;
    }
//    static public TypeMirror unwrapWildCardType(TypeMirror type) {
//        if (type instanceof Type.WildcardType) {
//            Type.WildcardType tp = (Type.WildcardType) type;
//            return unwrapWildCardType(tp.type);
//        }
//        return type;
//    }
//
    static public List<TypeMirror> getParametrizedTypes(TypeMirror type) {
        type = unwrapWildCardType(type);
        if (isDeclaredKind(type)) {
            return (List<TypeMirror>) ((DeclaredType) type).getTypeArguments();
        }
//        if (type instanceof Type.ClassType) {
//            Type.ClassType tp = (Type.ClassType) type;
//            return tp.allparams();
//        }
        return null;
    }

    // Resolved via supertypes: `class ItemList extends LinkedList<Item>` has no own type arguments
    static public TypeMirror findIterableElementType(ProcessingEnvironment processingEnv, TypeMirror type) {
        type = unwrapWildCardType(type);
        if (!isDeclaredKind(type)) return null;
        TypeElement iterable = processingEnv.getElementUtils().getTypeElement(Iterable.class.getCanonicalName());
        return findIterableElementType(processingEnv, type, processingEnv.getTypeUtils().erasure(iterable.asType()));
    }

    private static TypeMirror findIterableElementType(ProcessingEnvironment processingEnv, TypeMirror type, TypeMirror iterableErasure) {
        if (processingEnv.getTypeUtils().isSameType(processingEnv.getTypeUtils().erasure(type), iterableErasure)) {
            List<? extends TypeMirror> arguments = ((DeclaredType) type).getTypeArguments();
            return arguments.size() == 1 ? arguments.get(0) : null;
        }
        for (TypeMirror superType : processingEnv.getTypeUtils().directSupertypes(type)) {
            TypeMirror elementType = findIterableElementType(processingEnv, superType, iterableErasure);
            if (elementType != null) return elementType;
        }
        return null;
    }

    static public boolean isSameMethodInputs(ProcessingEnvironment processingEnv, List<TypeWithVariableInfo> inputs1, MethodApiFullSyntax syntaxMethod) {
        if (syntaxMethod == null) return false;
        return isSameMethodInputs(processingEnv, inputs1, syntaxMethod.getParams());
    }

    static public boolean isSameMethodInputs(ProcessingEnvironment processingEnv, List<TypeWithVariableInfo> inputs1, List<TypeWithVariableInfo> inputs2) {
        if (inputs1 == null && inputs2 == null) return true;
        if (inputs1 == null || inputs2 == null) return false;

        if (inputs1.size() != inputs2.size()) return false;


        for (int i = 0; i < inputs1.size(); i++) {
            TypeWithVariableInfo param1 = inputs1.get(i);
            TypeWithVariableInfo param2 = inputs2.get(i);
            if (!isSame(processingEnv, param1.getVariableType(), param2.getVariableType())) return false;
        }
        return true;
    }

    public static boolean isSameType(ProcessingEnvironment processingEnv, TypeMirror var1, TypeMirror var2) {
        if (processingEnv.getTypeUtils().isSameType(var1, var2)) return true;

        // temporary detection same type - TypeUtils.isSameType is sometimes not working in kotlin
        if (Objects.equals(var1 + "", var2 + "")) {
            //boolean eq = processingEnv.getTypeUtils().isSameType(processingEnv.getTypeUtils().erasure(var1), processingEnv.getTypeUtils().erasure(var2));
            //processingEnv.getMessager().printMessage(Diagnostic.Kind.WARNING, "DEBUG: type strings equals ("+eq+")  " + var1 + "("+var1.getClass().getCanonicalName()+")" + " / " + var2+"("+var2.getClass().getCanonicalName()+")");
            return true;
        }

        return false;
    }

    public static boolean isSameTypes(ProcessingEnvironment processingEnv, Class clsType, TypeMirror... types) {
        if (types == null || types.length == 0) return false;

        TypeMirror type = processingEnv.getElementUtils().getTypeElement(clsType.getCanonicalName()).asType();
        for (TypeMirror tp : types) {
            if (!TypeUtils.isSameType(processingEnv, type, tp)) return false;
        }

        return true;
    }

    //  @return {@code true} if and only if the first type is d subtype of the second
    static public boolean isSame(ProcessingEnvironment processingEnv, TypeInfo type1, TypeInfo type2) {
        if (type1 == null && type2 == null) return true;
        if (type1 == null || type2 == null) return false;
        return isSame(processingEnv, type1.getType(processingEnv), type2.getType(processingEnv));
    }

    static public boolean isSame(ProcessingEnvironment processingEnv, TypeMirror type1, TypeMirror type2) {
        if (type1 == null && type2 == null) return true;
        if (type1 == null || type2 == null) return false;
        return TypeUtils.isSameType(processingEnv, type1, type2);
    }

    static public boolean isAssignable(ProcessingEnvironment processingEnv, TypeMirror type1, TypeMirror type2) {
        if (type1 == null && type2 == null) return true;
        if (type1 == null || type2 == null) return false;
        return processingEnv.getTypeUtils().isAssignable(processingEnv.getTypeUtils().erasure(type1), processingEnv.getTypeUtils().erasure(type2));
    }

    public static boolean isAssignableTypes(ProcessingEnvironment processingEnv, Class clsType, TypeMirror... types) {
        if (types == null || types.length == 0) return false;

        TypeMirror type = processingEnv.getTypeUtils().erasure(processingEnv.getElementUtils().getTypeElement(clsType.getCanonicalName()).asType());

        for (TypeMirror tp : types) {
            TypeMirror erasureTP = processingEnv.getTypeUtils().erasure(tp);
            if (!processingEnv.getTypeUtils().isAssignable(erasureTP, type)) return false;
        }

        return true;
    }

    public static boolean isArrayType(ProcessingEnvironment processingEnv, TypeMirror type) {
        TypeMirror erasureTP = processingEnv.getTypeUtils().erasure(type);
        return isArrayKind(erasureTP);
    }

    public static boolean isArrayOrCollection(ProcessingEnvironment processingEnv, TypeMirror... types) {
        TypeMirror type = processingEnv.getTypeUtils().erasure(processingEnv.getElementUtils().getTypeElement(Collection.class.getCanonicalName()).asType());
        for (TypeMirror tp : types) {
            TypeMirror erasureTP = processingEnv.getTypeUtils().erasure(tp);
            if (!processingEnv.getTypeUtils().isAssignable(erasureTP, type) && !isArrayKind(erasureTP)) return false;
        }
        return true;
    }

    public static boolean isCollectionType(ProcessingEnvironment processingEnv, TypeMirror type) {
        if (type == null || isArrayType(processingEnv, type)) return false;
        return isArrayOrCollection(processingEnv, type);
    }

    static public ExecutableType findExecutableType(ProcessingEnvironment processingEnv, TypeMirror owner, ExecutableElement element) {
        return (ExecutableType) processingEnv.getTypeUtils().asMemberOf((DeclaredType) owner, element);
    }

    // Unlike findDeclaredType(), keeps primitive field types
    static public TypeMirror findTypeMirror(ProcessingEnvironment processingEnv, TypeMirror owner, VariableElement element) {
        if (isDeclaredKind(owner)) {
            return processingEnv.getTypeUtils().asMemberOf((DeclaredType) owner, element);
        }
        return element.asType();
    }

    static public DeclaredType findDeclaredType(ProcessingEnvironment processingEnv, TypeMirror owner, VariableElement element) {
        if (isDeclaredKind(owner)) {
            TypeMirror typeMirror = processingEnv.getTypeUtils().asMemberOf((DeclaredType) owner, element);
            if (isDeclaredKind(typeMirror)) {
                return (DeclaredType) typeMirror;
            }

            return (DeclaredType) owner;
        }

        if (isDeclaredKind(element.asType())) {
            return (DeclaredType) element.asType();
        }


        throw new IllegalStateException("Not Implemented yet!!!");
    }

    static public String createNullValue(TypeMirror type) {
        if (type == null) return null;
        if (type instanceof NoType) return null;
        if (!type.getKind().isPrimitive()) return "null";
        switch (type.getKind()) {
            case BOOLEAN:
                return "false";
            case INT:
            case SHORT:
            case LONG:
                return "0";
            case FLOAT:
                return "0.0f";
            case DOUBLE:
                return "0.0";
            case BYTE:
                return "(byte) 0";
            case CHAR:
                return "'0'";
        }

        throw new IllegalStateException("Nemapovany typ " + type);
    }

    static public TypeMirror convertToTypeMirror(ProcessingEnvironment processingEnv, Class cls) {
        if (cls == null) return null;
        return convertToTypeMirror(processingEnv, cls.getCanonicalName());
    }

    static public TypeMirror convertToTypeMirror(ProcessingEnvironment processingEnv, String className) {
        if (className == null) return null;

        if (int.class.getCanonicalName().equals(className)) {
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.INT);
        }

        if (boolean.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.BOOLEAN);
        if (int.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.INT);
        if (long.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.LONG);
        if (float.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.FLOAT);
        if (double.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.DOUBLE);
        if (byte.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.BYTE);
        if (short.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.SHORT);
        if (char.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.CHAR);
        if (void.class.getCanonicalName().equals(className))
            return processingEnv.getTypeUtils().getPrimitiveType(TypeKind.VOID);

        try {
            return processingEnv.getElementUtils().getTypeElement(className).asType();
        } catch (Exception e) {
            return null;
        }
    }

    static public String findPackageName(TypeMirror typeMirror) {
        NoType pck = findPackageType(typeMirror);
        if (pck == null) return null;
        return pck.toString();
    }

    static public NoType findPackageType(TypeMirror typeMirror) {
        TypeMirror topElementType = findTopElementType(typeMirror);
        if (topElementType == null) {
            return null;
        }

        Element parent = ((DeclaredType)topElementType).asElement().getEnclosingElement();
        if (parent == null) {
            return null;
        }
        TypeMirror parentType = parent.asType();
        if (parentType instanceof NoType) {
            return (NoType) parentType;
        }
        return null;
    }

    static public DeclaredType findTopElementType(TypeMirror typeMirror) {
        if (typeMirror == null) return null;
        if (typeMirror.getKind() != TypeKind.DECLARED) return null;

        if (!isDeclaredKind(typeMirror)) return null;

        DeclaredType declaredType = (DeclaredType) typeMirror;
        Element element = declaredType.asElement();


        Element owner = element.getEnclosingElement();
        if (owner!=null) {
            DeclaredType parentType = findTopElementType(owner.asType());
            if (parentType != null) {
                return parentType;
            }
        }

        return declaredType;
    }

    private static Class[] cls1 = {
            java.lang.Enum.class, ZoneId.class
    };
    private static Class[] cls2 = {
            java.lang.Boolean.class,
            java.lang.Byte.class, java.lang.Short.class,
            java.lang.Integer.class, java.lang.Long.class,
            java.lang.Float.class, java.lang.Double.class,
            java.lang.String.class, java.lang.Character.class,
            BigDecimal.class, BigInteger.class,
            LocalDate.class, LocalDateTime.class, LocalTime.class,
            ZonedDateTime.class, Instant.class,
            OffsetDateTime.class, OffsetTime.class,
            Year.class, YearMonth.class, MonthDay.class,
            Duration.class, Period.class
    };
    private static List<TypeMirror> _cls1 = null;
    private static List<TypeMirror> _cls2 = null;

    static private boolean isBaseOrPrimitiveType(ProcessingEnvironment processingEnv, TypeMirror source) {
        if (source.getKind().isPrimitive()) return true;

        if (_cls1 == null) {
            _cls1 = new ArrayList<>(cls1.length);
            _cls2 = new ArrayList<>(cls2.length);
            for (Class aClass : cls1) {
                _cls1.add(convertToTypeMirror(processingEnv, aClass));
            }
            for (Class aClass : cls2) {
                _cls2.add(convertToTypeMirror(processingEnv, aClass));
            }
        }

        // same
        for (TypeMirror typeMirror : _cls2) {
            if (isSameType(processingEnv, source, typeMirror)) return true;
        }

        for (TypeMirror typeMirror : _cls1) {
            if (processingEnv.getTypeUtils().isAssignable(source, typeMirror)) return true;
            if (processingEnv.getTypeUtils().isSubtype(source, typeMirror)) return true;
        }

        return false;
    }

    public static boolean isKnownImmutableType(ProcessingEnvironment processingEnv, TypeMirror inType) {
        if (inType == null) {
//            processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE, "unknown type  - NULL!");
            return true;
        }
        if (isBaseOrPrimitiveType(processingEnv, inType)) {
//            processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE, "primitive type " + inType);
            return true;
        }
        if (isEnunType(processingEnv, new TypeInfo(inType))) {
//            processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE, "imutable type " + inType);
            return true;
        }

//        processingEnv.getMessager().printMessage(Diagnostic.Kind.NOTE, "unknown type " + inType);
        return false;
    }

    public static boolean isEnunType(ProcessingEnvironment processingEnv, TypeInfo inType) {
        if (inType == null) return false;
        return isEnunType(processingEnv, inType.getType(processingEnv));
    }

    public static boolean isEnunType(ProcessingEnvironment processingEnv, TypeMirror inType) {
        if (inType == null) return false;
        Element element = processingEnv.getTypeUtils().asElement(inType);
        if (element == null) return false;
        return element.getKind() == ElementKind.ENUM;
    }

    public static List<String> getEnumValues(ProcessingEnvironment processingEnv, TypeInfo inType) {
        Element typeSymbol = processingEnv.getTypeUtils().asElement(inType.getType(processingEnv));
        //Preconditions.checkArgument(typeSymbol.getKind() == ElementKind.ENUM);
        return typeSymbol.getEnclosedElements().stream()
                .filter(a -> a.getKind() == ElementKind.ENUM_CONSTANT)
                .map(Element::toString).collect(Collectors.toList());
    }
}
