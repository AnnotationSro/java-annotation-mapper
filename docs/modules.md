# Maven modules and repository layout

The root `pom.xml` is a *parent POM* (`groupId=sk.annotation.library.jam`, `artifactId=jam-root`,
`packaging=pom`). The version is resolved through `${jam.version}` (`flatten-maven-plugin` running
in `resolveCiFriendliesOnly` mode).

## Active modules (always built)

| Module          | Purpose                                                                              |
|-----------------|--------------------------------------------------------------------------------------|
| `jam-common`    | Public API: annotations, runtime utilities (`MapperUtil`, context, cache).           |
| `jam-processor` | `AbstractProcessor` implementation – generates `*JAMImpl.java` sources at compile.   |

## Optional modules enabled by profiles

| Module                               | Activation                | Purpose                                                |
|--------------------------------------|---------------------------|--------------------------------------------------------|
| `jam-tests`                          | profile `-Prun-jam-tests` | Aggregator of integration tests, never deployed.       |
| `jam-tests/jam-tests-minimum`        | inherits from `jam-tests` | Reference examples ex1–ex28 used as mapper tests.      |
| `jam-tests/jam-tests-with-lombok`    | inherits from `jam-tests` | Tests verifying the generator with Lombok DTOs.        |
| `jam-tests/jam-tests-kotlin`         | `jam-tests` + profile `jdk11` | Kotlin sources processed by JAM through kapt (ex35–ex40). |
| `jam-tests/jam-tests-coverage`       | profile `-Pcoverage`      | Aggregated JaCoCo report of `jam-processor` + `jam-common` (without annotations). |

The `jam-tests` module is **intentionally excluded** from regular builds so that test JARs never
get deployed to public Maven repositories. CI activates it through `Jenkinsfile` and
`.github/workflows/ci.yml`.

## Source layout of `jam-common`

```
jam-common/
  src/main/java/                 ← portable code, compiled in every profile
  src/main/java-jdk11plus/       ← extra sources added only by the jdk11 profile
    module-info.java             ← JPMS module `jam.common`
```

## Source layout of `jam-processor`

```
jam-processor/
  src/main/java/                       ← shared processor code (AbstractProcessor)
  src/main/java-jdk8/                  ← variant for JDK 8 (profile -Pjdk8)
    .../JdkPackageUtils.java           ← empty implementation (API does not exist)
  src/main/java-jdk11plus/             ← variant for JDK 11+ (default profile -Pjdk11)
    module-info.java                   ← JPMS module `jam.compiler`
    .../JdkPackageUtils.java           ← uses getAllPackageElements()
  src/main/resources-final/META-INF/services/
    javax.annotation.processing.Processor  ← SPI registration of the processor
```

The `build-helper-maven-plugin` in each profile (`jdk8` / `jdk11`) registers the matching
`java-jdkXX` directory as an additional source root.

See [jdk-compatibility.md](jdk-compatibility.md) for the reasoning behind having two variants.
