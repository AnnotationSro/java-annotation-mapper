# Architecture and annotation processing flow

## Entry point – `AnnotationJamMapperProcessor`

`sk.annotation.library.jam.processor.AnnotationJamMapperProcessor` extends
`javax.annotation.processing.AbstractProcessor` and:

1. `getSupportedSourceVersion()` returns `SourceVersion.latestSupported()` – this avoids the need
   for a hard-coded `@SupportedSourceVersion`, so the processor works on newer JDKs without
   warnings.
2. `getSupportedAnnotationTypes()` only returns `@sk.annotation.library.jam.annotations.Mapper`.
3. `process(...)` collects in the first round all elements annotated with `@Mapper` and in the
   following rounds generates a `*JAMImpl.java` class for each of them via `JavaClassWriter`.
4. The processor version is read from `META-INF/maven/.../pom.properties` (copied by
   `maven-resources-plugin` in the `process-classes` phase, see `jam-processor/pom.xml`).

## Main packages

```
sk.annotation.library.jam.processor
├── AnnotationJamMapperProcessor        – entry point
├── Constants                            – constants (postfixes, naming)
├── data/                                – domain model used for code generation
│   ├── MapperClassInfo                  – metadata about a Mapper class
│   ├── BodyGenerator                    – method body generator
│   ├── mapi/MethodApiKey, MethodInfo    – keys used to recognise API methods
│   ├── confwrappers/                    – field configuration (mapping, accessors)
│   ├── constructors/                    – constructor invocation strategies
│   ├── generator/                       – per-row value transformations
│   └── keys/                            – cache keys (interceptors, …)
├── sourcewriter/                        – serialisation of generated Java
│   ├── JavaClassWriter                  – writes the `.java` file through `Filer`
│   ├── SourceGenerator                  – PrintWriter wrapper
│   └── ImportsTypeDefinitions           – import management
└── utils/                               – helpers
    ├── ElementUtils                     – `javax.lang.model` helpers
    ├── TypeUtils, TypeMethodUtils       – `TypeMirror` analysis
    ├── ApiUtil, NameUtils, FeatureSourceUtils
    ├── LombokUtil                       – Lombok getter/setter detection
    ├── annotations/                     – annotation value extraction
    ├── commons/                         – tiny in-house StringUtils, ObjectUtils,
    │                                       StringEscapeUtils (avoids apache-commons-text)
    └── JdkPackageUtils                  – **JDK-specific variant**, see below
```

## Generation flow for a single mapper

```
@Mapper interface UserMapper
       │
       ▼
roundEnv.getElementsAnnotatedWith(Mapper.class)
       │
       ▼
MapperClassInfo.getOrCreate(env, typeElement)
       │   – collects Method API (MethodApiFullSyntax),
       │   – detects accessors for each field (direct field / getter+setter /
       │     Lombok-annotated field),
       │   – resolves per-field configuration through FieldConfigurationResolver,
       │   – caches TypeMethodUtils, TypeUtils results.
       ▼
JavaClassWriter.writeSourceCode(env)
       │   – uses processingEnv.getFiler().createSourceFile() to write
       │     `<originalFqn>JAMImpl.java`.
       │   – Adds @JamGenerated, optionally @Component (Spring) / @Named (CDI).
       │   – Method bodies are produced by BodyGenerator and `generator/` subclasses.
       ▼
javac then compiles the generated source together with the existing code.
```

## Choosing a method generator

For every source → destination type pair without a user-defined method,
`AbstractMethodSourceInfo.findBestMethodGenerator` picks the first match:

1. `Map` → `Map` – `SimpleMethodApi_Map_SourceInfo`.
2. collection / array → collection / array – `SimpleMethodApi_Collection_SourceInfo`.
3. list wrapper ↔ collection / array – `SimpleMethodApi_CollectionWrapper_SourceInfo`. A wrapper is a
   non-JDK class whose only property is a collection / array, e.g. the JAXB `Items { List<Item> item; }`.
4. simple values (primitives, immutables, …) – `SimpleMethodApi_RowTransform_SourceInfo`.
5. enum → enum – `SimpleMethodApi_Enum_SourceInfo`.
6. anything else – field by field copy, `SimpleMethodApi_CopyField_SourceInfo`.

A destination collection without a setter (JAXB "live list") is filled in place through its getter
(`FieldValueAccessData.isFilledViaGetter`). It requires a non-final backing field of the same name, so
computed or immutable collections are left alone and still reported as not writable.

## Runtime API

In `jam-common`:

- `MapperUtil.getMapper(Class<T>)` – tries to find `<fqn>JAMImpl` via the target's classloader,
  then `Thread.contextClassLoader`, then `MapperUtil`'s classloader. As a fallback it tries
  `java.util.ServiceLoader`. The result is cached in a static `HashMap`.
- `MapperUtil.doInMapperContext(IRunInMapper)` – sets up a per-thread `MapperRunCtxData` that
  generated methods can use for shared cache, cycle detection, etc.
- `MapperRunCtxData`, `MapperRunCtxDataHolder`, `IRunInMapper`, `DefaultInstanceCache`,
  `InstanceCache`, `InstanceCacheValue` – supporting runtime classes for the mapping context.

## SPI registration of the processor

The processor is registered through the standard Service Provider Interface:

```
jam-processor/src/main/resources-final/META-INF/services/javax.annotation.processing.Processor
└── sk.annotation.library.jam.processor.AnnotationJamMapperProcessor
```

The `resources-final` directory is deliberate – `maven-resources-plugin` copies it during
`process-classes` (after compilation), so that the `Filer` does not pick the processor up while
compiling the processor itself.
