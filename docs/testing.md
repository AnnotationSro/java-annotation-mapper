# Testing

## `jam-tests` module

Aggregator for integration tests. **It is not part of the default `<modules>` in the parent POM**;
it is activated through the `-Prun-jam-tests` profile. This way the tests never end up in the
published artifacts.

```xml
<profile>
  <id>run-jam-tests</id>
  <modules>
    <module>jam-tests</module>
  </modules>
</profile>
```

Test dependencies:

- `junit:junit:4.13.1` (test scope) – existing tests still use JUnit 4.
- `junit-jupiter-api/engine:5.8.1` – available from the parent POM, usable in new tests.
- `mockito-core:1.9.5` – legacy version, JDK 11+ usage needs to be re-verified before adopting.

## Submodules

### `jam-tests-minimum`

Main suite – covers examples **ex1 – ex32**:

- `ex1–ex5` – basic DTOs, nested mapping, lists.
- `ex10` – aggregation mapper.
- `ex12` – immutable mapping (constructor-based).
- `ex19–ex22` – reference types, sub-types, custom converters.
- `ex23` – generics.
- `ex29` – JAXB (xjc) shapes: list wrapper elements and collections without setters.
- `ex31` – `@Context` values: passed to interceptors and converters through lists and nested objects (deferred loaders).
- `ex32` – `@InstanceFactory`: the destination entity is found (or created) first, then fields are copied.

Every example consists of a `XxxInput.java` / `XxxOutput.java` pair + `XxxMapper.java` in
`src/main/java` and a `XxxMapperTest.java` in `src/test/java`.

### `jam-tests-with-lombok`

Inherits `jam-tests-minimum` (as a Maven dependency) and adds Lombok `1.18.42` (provided scope).
The previous version was `1.18.24` – **the upgrade was needed for JDK 21/25 compatibility**.

The module verifies that:

- `LombokUtil#findLombokPublicGetter/Setter` detects the generated accessors correctly.
- `@Data`, `@Getter`, `@Setter` (including `AccessLevel.PUBLIC`) are accepted.
- The processor does not crash when Lombok output is not yet visible during the current processing
  round (annotation processing ordering).

### `jam-tests-kotlin`

Sanity test that the generated `*JAMImpl.java` classes are usable from Kotlin. Built with Gradle
(`build.gradle.kts` when present), not Maven – which is why it is not part of the `mvn` build. The
file `target/generated-sources/annotations/.../SimpleMapperJAMImpl.java` is committed in the repo
as a reference for what the generated code looks like.

## Running tests

```bash
# All tests on the current JDK profile
mvn clean test -Prun-jam-tests

# Specific JDK
mvn clean test -Pjdk8,-jdk11,run-jam-tests
mvn clean test -P-jdk8,jdk11,run-jam-tests   # also used for 17/21/25

# Specific test class
mvn -pl jam-tests/jam-tests-minimum test -Prun-jam-tests \
    -Dtest=Ex22MapperWithCustomTest
```

CI reports JUnit XML through `**/target/surefire-reports/**/*.xml` (see `Jenkinsfile`).

## Tips when a test fails

- Inspect the generated class in `target/generated-sources/annotations/...` – it carries
  `@JamGenerated` and the indentation is preserved for readability (`SourceGenerator` handles
  indent).
- For unmappable cases the processor prints `Diagnostic.Kind.MANDATORY_WARNING` with a message
  like "Cannot generate : …" or "Cannot create MapperClassInfo : …".
- Check the active profile – if the `JdkPackageUtils` symbol is missing the build did not include
  the `java-jdkXX` variant (a `build-helper-maven-plugin` activation issue).
- Lombok problems → bump the Lombok version in `jam-tests-with-lombok/pom.xml`.
