# JAM – Java Annotation Mapper – Project overview

JAM (Java Annotation Mapper) is an **annotation processor** library that generates the
implementation of POJO-to-POJO mappers at compile time. It is inspired by the
**SELMA** project (http://www.selma-java.org/).

## Core principles

- A mapper is declared as an **interface** or **abstract class** annotated with `@Mapper`.
- At compile time, a `javax.annotation.processing.AbstractProcessor` generates an implementation
  class with the `JAMImpl` postfix (see `MapperUtil.constPostFixClassName`).
- No reflection at runtime – the mapper is plain compiled Java code.
- The only runtime dependency is **`jam-common.jar`** (~9.5 KB).

## Why use JAM over reflection-based mappers

- Errors are detected at compile time (missing fields, incompatible types, cycles).
- Very fast execution (no reflective overhead).
- DI container integration (Spring – `@EnableSpring`, CDI – `@EnableCDI`).
- Lombok support for `@Data` / `@Getter` / `@Setter` (including `AccessLevel.PUBLIC`).
- Solves common mapping problems: cyclic dependencies, shared context, instance caches,
  conversions between compatible types (WS, JAXB, DTO).

## Entry points

- **Consumer API** lives in `jam-common` (annotations `@Mapper`, `@FieldMapping`, …, helper
  classes `MapperUtil`, `MapperRunCtxData`).
- **Processor** lives in `jam-processor`, registered via SPI in
  `jam-processor/src/main/resources-final/META-INF/services/javax.annotation.processing.Processor`.

See [modules.md](modules.md) and [architecture.md](architecture.md) for details.
