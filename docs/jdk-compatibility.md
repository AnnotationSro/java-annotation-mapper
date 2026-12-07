# JDK compatibility and Compiler/Processing API differences

JAM is published as two independent flavours:

| Version               | Target JDK                          | Maven profile               |
|-----------------------|-------------------------------------|-----------------------------|
| `0.9.22` (default)    | JDK 11+ (tested up to JDK 25)       | `jdk11` (active by default) |
| `0.9.22-jdk8`         | JDK 8 (1.8)                         | `jdk8`                      |

The profile is selected via `-Pjdk8,-jdk11` or `-P-jdk8,jdk11`. The `jdk11` profile is the default
through `<activation><activeByDefault>true</activeByDefault></activation>`. To use `jdk8` you must
explicitly deactivate `jdk11` with `-jdk11`.

## How the two flavours are realised technically

In each profile the `build-helper-maven-plugin` registers an additional source root next to
`src/main/java`:

- `jdk8`  → adds `src/main/java-jdk8`
- `jdk11` → adds `src/main/java-jdk11plus`

These "variant" directories contain **the same classes in the same packages**, but with a different
implementation. The shared `src/main/java` can therefore import them without branching the code.

### Root `pom.xml` excerpt

```xml
<profile>
  <id>jdk8</id>
  <properties>
    <version-variant>-jdk8</version-variant>
    <maven.compiler.source>8</maven.compiler.source>
    <maven.compiler.target>8</maven.compiler.target>
  </properties>
</profile>
<profile>
  <id>jdk11</id>
  <activation><activeByDefault>true</activeByDefault></activation>
  <properties>
    <maven.compiler.source>11</maven.compiler.source>
    <maven.compiler.target>11</maven.compiler.target>
  </properties>
</profile>
```

`${version-variant}` is interpolated into `${jam.version}` (`0.9.22${version-variant}-SNAPSHOT`),
producing either `…-jdk8` or the non-suffixed artifact.

## Concrete Compiler/Processing API differences

### 1. `getAllPackageElements(CharSequence)` does not exist on JDK 8

The processor needs to look up a `PackageElement` even when `Elements#getPackageElement(CharSequence)`
returns `null` (which happens for names visible only through an unnamed module / classpath with no
active module). Since **JDK 9** the better API `Elements#getAllPackageElements(CharSequence)` is
available – it traverses multiple modules and packages of the same name.

Project solution – the `JdkPackageUtils` class in two variants:

`jam-processor/src/main/java-jdk8/.../JdkPackageUtils.java`:
```java
public class JdkPackageUtils {
    public static PackageElement getPackageElement(ProcessingEnvironment env, String name) {
        return null;   // API does not exist – fall back to "nothing"
    }
}
```

`jam-processor/src/main/java-jdk11plus/.../JdkPackageUtils.java`:
```java
public class JdkPackageUtils {
    public static PackageElement getPackageElement(ProcessingEnvironment env, String name) {
        Iterator<? extends PackageElement> it =
            env.getElementUtils().getAllPackageElements(name).iterator();
        return it.hasNext() ? it.next() : null;
    }
}
```

The shared `ElementUtils#findParentElement` first tries `getPackageElement(CharSequence)`
(available since JDK 6); if that returns `null` it falls back to `JdkPackageUtils.getPackageElement`,
which is "polymorphic" with respect to the JDK version – see `ElementUtils.java:83-91`.

### 2. JPMS `module-info.java` for JDK 9+ only

The `jdk11` profile adds `src/main/java-jdk11plus/module-info.java` as a source root. The file
declares the JPMS modules:

- `jam-common`    → `module jam.common { exports …annotations, …annotations.enums, …utils, …utils.cache; }`
- `jam-processor` → `module jam.compiler { requires java.compiler; requires jam.common; }`

For the `jdk8` profile `java-jdk11plus` is **not added at all**, so the `module-info` never reaches
the JAR and the artifact remains non-modular (correct, since JDK 8 has no JPMS).

> The comment in `jam-processor/.../module-info.java` notes that `requires jdk.compiler` is
> intentionally commented out – the processor does not need it right now but the line is left
> ready in case it ever uses `com.sun.tools.javac` paths (see item 5).

### 3. `tools.jar` disappears in JDK 9

On JDK 8 the compiler internals (`com.sun.tools.javac.*`) lived in `${java.home}/../lib/tools.jar`;
from **JDK 9** they moved into the `jdk.compiler` module and `tools.jar` disappeared.

The `jdk8` profile used to declare a `jdk.tools:jdk.tools:1.8.0` (provided) dependency as a
stand-in for `tools.jar`. It was **removed**:

- the processor uses only `javax.lang.model.*` / `javax.annotation.processing.*`, so `tools.jar`
  is not needed for compilation,
- the artifact is **not available in Maven Central** (mvnrepository.com lists it from third-party
  repositories only), so the JDK 8 build failed on GitHub Actions, which has no access to the
  company Nexus.

Tests compiling sources in-process (`JamTestCompiler`) use `ToolProvider.getSystemJavaCompiler()`,
which locates `tools.jar` on JDK 8 by itself.

### 4. `-proc:full` vs `-proc:only/none` on JDK 23+

`jam-tests/pom.xml` enables the following in the `jdk11` profile:

```xml
<plugin>
  <artifactId>maven-compiler-plugin</artifactId>
  <configuration><proc>full</proc></configuration>
</plugin>
```

The explicit value `full` for `-proc=` was introduced by `javac` in **JDK 21+** (JEP 459 – planned
changes to annotation processing). Setting it explicitly ensures that future `javac` versions do
not stop running processors implicitly, as the JEP describes. On older JDKs `full` matches the
previous default behaviour and `maven-compiler-plugin` 3.10+ accepts it.

> Note: `maven-compiler-plugin` 3.10.1 is pinned in the root `pluginManagement`. Newer versions
> (>= 3.13) have their own `-proc` defaults, but `proc=full` stays compatible.

### 5. `com.sun.tools.javac.*` internals – **deliberately unused**

In `MethodApiKey.java:54` there is a commented-out line:

```java
// methodType = new Type.MethodType(com.sun.tools.javac.util.List.from(...),
//                                  returnTypeMirror,
//                                  com.sun.tools.javac.util.List.<Type>nil(),
//                                  ((Type) parentElement.asType()).tsym);
```

This was the historical path that relied on internal javac APIs. These classes:

- on **JDK 8** lived in `tools.jar` (`com.sun.tools.javac.code.Type`, `Symbol`, `List` from
  `javac.util`),
- on **JDK 9+** they live in the `jdk.compiler` module, but **`--add-opens`/`--add-exports`** are
  required to access them from non-privileged code (the kind of trick Lombok uses).

JAM **intentionally dropped this dependency** and the whole code generation runs purely on the
portable `javax.lang.model.*` API. The replacement is `MethodInfo`
(`processor/data/mapi/MethodInfo.java`).

### 6. `SourceVersion.latestSupported()` instead of a fixed `@SupportedSourceVersion`

```java
@Override public SourceVersion getSupportedSourceVersion() {
    return SourceVersion.latestSupported();
}
```

This avoids the "*Supported source version 'RELEASE_8' from annotation processor … less than
-source*" warning on JDK 9, 11, 17, 21, 25. The trade-off: if a future JDK introduces new
constructs (`record`, `sealed`, …) the processor advertises that it understands them, so it must at
least ignore them gracefully – today JAM operates on POJO / Lombok-DTO models, so this is not a
problem.

### 7. Lombok compatibility across JDK

`jam-tests-with-lombok` uses Lombok `1.18.42` (with the previous version `1.18.24` left as a
comment). Lombok itself is sensitive to changes in `com.sun.tools.javac`; the version bump was
needed for JDK 21/25 support. The JAM processor works only through `javax.lang.model` (`LombokUtil`
reads annotation values, it never touches Lombok runtime). Thanks to that JAM does not depend on
any particular Lombok version.

## CI test matrix

GitHub Actions (`.github/workflows/ci.yml`, see [build-and-release.md](build-and-release.md#github-actions))
runs the same test matrix (JDK 8, 11, 17, 21, 25, Zulu) on every push to `master` and on every pull
request. Coverage is measured on every JDK and merged per source line.

`Jenkinsfile` runs tests against:

| Stage           | SDK              | Active profiles                      |
|-----------------|------------------|--------------------------------------|
| `Tests jdk-8`   | `8.0.462-zulu`   | `-Pjdk8,-jdk11,run-jam-tests`        |
| `Tests jdk-11`  | `11.0.29-zulu`   | `-P-jdk8,jdk11,run-jam-tests`        |
| `Tests jdk-17`  | `17.0.17-zulu`   | `-P-jdk8,jdk11,run-jam-tests`        |
| `Tests jdk-21`  | `21.0.9-zulu`    | `-P-jdk8,jdk11,run-jam-tests`        |
| `Tests jdk-25`  | `25.0.1-zulu`    | `-P-jdk8,jdk11,run-jam-tests`        |
| Deploy `jdk-8`  | `8.0.462-zulu`   | `-Pjdk8,-jdk11`                      |
| Deploy `jdk-11` | `11.0.29-zulu`   | `-P-jdk8,jdk11`                      |

> Maven version is pinned to **3.9.6** in CI.
>
> Note that **JDK 17, 21 and 25 are tested with the `jdk11` profile** – the processor's binary API
> is the same, only `module-info` and `JdkPackageUtils` come from `java-jdk11plus`. This covers
> typical production runtimes without separate `-jdk17`, `-jdk21`, … artifacts.

## Summary: where things tend to break when the JDK changes

| Area                                              | JDK boundary | Action in the project                                                                    |
|---------------------------------------------------|--------------|------------------------------------------------------------------------------------------|
| `getAllPackageElements`                           | 8 → 9        | `JdkPackageUtils` ships in two source variants.                                          |
| JPMS `module-info`                                | 8 → 9        | Added only by the `jdk11` profile.                                                       |
| `tools.jar` / `com.sun.tools.javac.*`             | 8 → 9        | Dropped; only `javax.lang.model.*` is used. No `jdk.tools` dependency (not in Central).  |
| Default `-source/-target`                         | 17 → 21+     | Driven through properties in the maven-compiler-plugin.                                  |
| "Supported source version" warning                | every JDK    | Solved by `SourceVersion.latestSupported()`.                                             |
| Default-on annotation processing                  | 21 → 23+     | `<proc>full</proc>` in `jam-tests`.                                                      |
| Lombok compatibility                              | every JDK    | Test module uses an upgraded `1.18.42`.                                                  |
| Strong encapsulation (`--illegal-access`)         | 16 → 17      | Not applicable – no internal `sun.*` / `com.sun.tools.*` classes are used.               |
