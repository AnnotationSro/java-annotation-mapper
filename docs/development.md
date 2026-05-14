# Development guide

## Requirements

- **JDK** matching the profile (default 11+, supported 8, 11, 17, 21, 25).
- **Maven** 3.9.6 (CI). Locally any 3.9.x works.
- IntelliJ IDEA – `.idea/` and `.run/` configurations are kept in the repo.
- Optional SDKMAN! (`sdk install java 21.0.9-zulu`).

## Mapper structure and expectations

- `@Mapper` `interface` or `abstract class`.
- A method must follow one of the supported shapes:
  - `Out map(In in)`  – immutable mapping.
  - `void update(In in, @Return Out out)` or `Out update(In in, @Return Out out)` – update graph.
  - Optional parameters annotated `@Context("key")` for shared state.
- For Lombok DTOs the class or field must declare `@Data`, `@Getter`, `@Setter`
  (`AccessLevel.PUBLIC`); detection lives in `LombokUtil`.

## Running the processor during development

The processor is registered through SPI – it is enough to put `jam-processor` on the classpath of
the consumer module. Recommended Maven setup:

```xml
<dependency>
    <groupId>sk.annotation.library.jam</groupId>
    <artifactId>jam-common</artifactId>
    <version>${jam.version}</version>
</dependency>
<dependency>
    <groupId>sk.annotation.library.jam</groupId>
    <artifactId>jam-processor</artifactId>
    <version>${jam.version}</version>
    <scope>provided</scope>
</dependency>
```

> The `…-jdk8` flavour is for JDK ≤ 10, the default flavour is for JDK ≥ 11. See
> [jdk-compatibility.md](jdk-compatibility.md).

## Debugging the processor

1. Add `System.err.println(...)` or `processingEnv.getMessager().printMessage(...)` in
   `jam-processor/src/main/java/.../AnnotationJamMapperProcessor.java`.
2. Build with `mvn -X clean test -Prun-jam-tests` (Maven debug log).
3. To attach a debugger set
   `MAVEN_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=*:5005"`.
4. IntelliJ run configurations under `.run/` are shared. Local `.iml` files are gitignored; the
   `.idea` folder is shared for project consistency – do not push personal tweaks.

The module `jam-processor-debug-test` (gitignored) is the place for a local throwaway test wired
through the `run-jam-custom-module-for-debug-test` profile (a placeholder in the parent `pom.xml`).

## Generated sources

`maven-compiler-plugin` writes them into `target/generated-sources/annotations/` of the current
module. The file
`jam-tests-kotlin/target/generated-sources/annotations/.../SimpleMapperJAMImpl.java` is committed
as a reference example. IntelliJ adds the folder to the source path automatically.

## Commit conventions

See `git log` – short prefixes are used:

- `fix: …`              – bug fix.
- `release …`            – release commit.
- `new dev …` / `next dev …` – version bumps.
- (English is fine; existing commits mix en/sk.)

## When adding a new processor feature

1. New endpoint in `jam-common/annotations` (API first).
2. Wire-up in `MapperClassInfo`, `BodyGenerator`, optionally a new subclass under
   `processor/data/generator/`.
3. Test in `jam-tests-minimum/src/main/java/sk/annotation/library/jam/example/exNN/` + a test
   class in `src/test/java`.
4. Make sure no JDK 9+ API is required. If it is, follow the `JdkPackageUtils` pattern (variant in
   `java-jdk8` with a stub).
5. Locally `mvn clean test -Prun-jam-tests`; CI then verifies JDK 8/11/17/21/25.
