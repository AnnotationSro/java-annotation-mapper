# Annotation reference (`jam-common`)

All annotations use `@Retention(RetentionPolicy.CLASS)` (visible to the processor at compile time,
not needed at runtime).

## Type-level annotations

| Annotation                | Target                  | Purpose                                                                                                            |
|---------------------------|-------------------------|--------------------------------------------------------------------------------------------------------------------|
| `@Mapper`                 | `TYPE`                  | Main annotation – marks the mapper interface/abstract class. `defaultErrorConfig()` controls reporting strictness. |
| `@MapperConfig`           | `TYPE, PACKAGE, METHOD` | Configuration (fieldMapping, fieldIgnore, immutable, withCustom, applyWhen).                                       |
| `@JamPackageConfig`          | `TYPE`                  | The class's `@MapperConfig` applies to its package and sub-packages, like on `package-info.java`, and overrides it (for Kotlin: `@JamPackageConfig @MapperConfig(...) object JamConfig`). Priority: method > class > `@JamPackageConfig` > `package-info.java` > parent package; the stronger `@FieldMapping` wins for the same destination field. |
| `@EnableSpring`           | `TYPE`                  | The generated mapper is annotated `@Component` (optionally a `beanName`).                                          |
| `@EnableCDI`              | `TYPE`                  | CDI counterpart (`@Named` + scope).                                                                                |
| `@DisableMapperFeature`   | `TYPE`                  | Disables specific `MapperFeature`s (cycles, context, …).                                                           |
| `@JamVisibility`          | `TYPE`                  | Controls visibility of the generated helper methods.                                                               |
| `@JamGenerated`           | (internal)              | Marker added to generated classes.                                                                                 |

## Method-level annotations

| Annotation         | Purpose                                                                                                                                                                                                                                                                                       |
|--------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `@InstanceFactory` | The method only provides the destination instance (e.g. loads an entity by id); fields are then copied by the generated code, `null` means "create a new instance". Signature `Dst m(Src)` or `Dst m()`, optionally with `@Context` params; on the mapper or on a public method of an injected field. Not called when the destination is passed in (`@Return`). Without it, `Dst m(Src)` is a converter doing the whole mapping. |

```java
@InstanceFactory
protected ObjEntity createOrFindEntityById(ObjDTO dto) {
    if (dto == null || dto.getId() == null) return null;   // => new ObjEntity()
    return em.find(ObjEntity.class, dto.getId());
}
```

## Parameter-level annotations

| Annotation     | Purpose                                                                                                           |
|----------------|-------------------------------------------------------------------------------------------------------------------|
| `@Return`      | The parameter is both input and the return target (update graph). `value()` can disable write.                    |
| `@Context`     | The parameter is a shared context (default key `"ctx"`). Special keys: `Context.jamConfif`, `Context.jamContext`. |

## Field configuration (nested annotations)

| Annotation          | Purpose                                                                                                                                                                                                                                 |
|---------------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `@FieldMapping`     | Maps individual fields (`s` source, `d` destination) including converters (`methodNameS2D`, `methodNameD2S`). Direction can be suppressed via `ignoreDirectionS2D`/`D2S`. Type/package filters via `sTypes/dTypes/sPackages/dPackages`. |
| `@FieldIgnore`      | Ignores fields (`value()`) in given types/packages (`types`/`packages`). Strategy in `IgnoreType`.                                                                                                                                      |
| `@ConfigGenerator`  | Generates mapping aliases for whole types / packages and controls error reporting.                                                                                                                                                      |

## Enums (`jam-common.../annotations/enums`)

| Enum                    | Values (abbrev.)                                          | Where used                            |
|-------------------------|-----------------------------------------------------------|---------------------------------------|
| `ConfigErrorReporting`  | `ERRORS` / `WARNINGS_ONLY` / …                            | Default reporting severity.           |
| `MapperFeature`         | (internal switches)                                       | `@DisableMapperFeature`.              |
| `MapperVisibility`      | `PUBLIC` / `PROTECTED` / …                                | `@JamVisibility`.                     |
| `IocScope`              | `DEFAULT` / `SINGLETON` / …                               | Spring/CDI scope.                     |
| `IgnoreType`            | `IGNORE_ALL` / …                                          | `@FieldIgnore.ignored()`.             |
| `ApplyFieldStrategy`    | (strategies for when to apply a mapping)                  | `@MapperConfig.applyWhen()`.          |

## Mapper example

```java
@Mapper
@EnableSpring
@MapperConfig(
    fieldMapping = @FieldMapping(s = "firstName", d = "givenName"),
    fieldIgnore  = @FieldIgnore(value = "internalId")
)
public interface UserMapper {
    UserOutDto map(UserInDto in);
    UserOutDto update(UserInDto in, @Return UserOutDto out);
}
```

Generated class: `UserMapperJAMImpl` (`MapperUtil.constPostFixClassName = "JAMImpl"`).
Obtaining an instance: `MapperUtil.getMapper(UserMapper.class)`.
