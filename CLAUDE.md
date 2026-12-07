# CLAUDE.md

Navigation entry point for Claude Code and for new contributors arriving at the
**java-annotation-mapper** (JAM) repository.

## Language policy

> **All documentation, source comments and identifiers in this repository MUST be in English.**
> This includes:
>
> - every file under `docs/`,
> - every Javadoc, line and block comment in `jam-common`, `jam-processor` and `jam-tests/*`,
> - commit messages, PR descriptions and code review notes (English is preferred even though
>   existing history contains a few Slovak commits).
>
> Any new note added to the code or to a Markdown document in this repository should be written in
> English. If a Slovak comment is encountered while editing a file, translate it to English as part
> of the change.

## TL;DR

- **JAM = Java Annotation Mapper** – compile-time mapper generator between POJOs. No reflection.
- The main annotation is `@Mapper` (module `jam-common`); the processor lives in `jam-processor`.
- Build with **Maven** using two JDK profiles: `jdk8` and `jdk11` (default, also used for 17/21/25).
- Tests only run with the `-Prun-jam-tests` profile (CI verifies JDK 8/11/17/21/25 on GitHub Actions
  and Jenkins; coverage via `-Pcoverage`).

## Detailed documentation

The full documentation is split across the [`docs/`](docs/) directory:

| Document                                              | Contents                                                                |
|-------------------------------------------------------|-------------------------------------------------------------------------|
| [docs/overview.md](docs/overview.md)                  | Project overview, principles, why use JAM.                              |
| [docs/modules.md](docs/modules.md)                    | Maven modules, structure of `src/main/java-jdkX` directories.            |
| [docs/architecture.md](docs/architecture.md)          | Processor architecture, generation flow, runtime API.                   |
| [docs/annotations.md](docs/annotations.md)            | Reference of every public annotation and enum.                          |
| [docs/jdk-compatibility.md](docs/jdk-compatibility.md)| **Differences in the compiler / processing API across JDK 8/9/11/17/21/25** and how they are handled in the project. |
| [docs/build-and-release.md](docs/build-and-release.md)| Maven profiles, coverage, GitHub Actions, Jenkins pipeline, distribution. |
| [docs/development.md](docs/development.md)            | Development guide, processor debugging, conventions.                    |
| [docs/testing.md](docs/testing.md)                    | Test modules, running tests, debugging failures.                        |

## Development quick start

```bash
# Default build (JDK 11+)
mvn clean install

# JDK 8 build
mvn clean install -Pjdk8,-jdk11

# Tests
mvn clean test -Prun-jam-tests
```

## Key entry points

- Processor: `jam-processor/src/main/java/sk/annotation/library/jam/processor/AnnotationJamMapperProcessor.java`
- SPI registration: `jam-processor/src/main/resources-final/META-INF/services/javax.annotation.processing.Processor`
- Public API: `jam-common/src/main/java/sk/annotation/library/jam/annotations/`
- Runtime utilities: `jam-common/src/main/java/sk/annotation/library/jam/utils/MapperUtil.java`
- JDK-specific variants:
  - `jam-processor/src/main/java-jdk8/.../JdkPackageUtils.java` (stub for JDK 8)
  - `jam-processor/src/main/java-jdk11plus/.../JdkPackageUtils.java` (uses `getAllPackageElements`)
  - `jam-processor/src/main/java-jdk11plus/module-info.java` (JPMS module, JDK 9+ only)
  - `jam-common/src/main/java-jdk11plus/module-info.java` (JPMS module, JDK 9+ only)

See [docs/jdk-compatibility.md](docs/jdk-compatibility.md) for the full reasoning.

## Original README

Library-consumer-facing usage examples are kept in the top-level [README.md](README.md).
