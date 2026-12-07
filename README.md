<!--                                                                           -->
<!--  Copyright 2019 - Annotation,s.r.o.                                         -->
<!--                                                                           -->
<!--  Licensed under the Apache License, Version 2.0 (the "License");          -->
<!--  you may not use this file except in compliance with the License.         -->
<!--  You may obtain a copy of the License at                                  -->
<!--                                                                           -->
<!--           http://www.apache.org/licenses/LICENSE-2.0                      -->
<!--                                                                           -->
<!--  Unless required by applicable law or agreed to in writing, software      -->
<!--  distributed under the License is distributed on an "AS IS" BASIS,        -->
<!--  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. -->
<!--  See the License for the specific language governing permissions and      -->
<!--  limitations under the License.                                           -->
<!--                                                                           -->

[![CI](https://github.com/AnnotationSro/java-annotation-mapper/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/AnnotationSro/java-annotation-mapper/actions/workflows/ci.yml)
[![codecov](https://codecov.io/gh/AnnotationSro/java-annotation-mapper/branch/master/graph/badge.svg)](https://codecov.io/gh/AnnotationSro/java-annotation-mapper)

## JAM as Java Annotation Mapper is mapping at compile time without reflection !

# What is JAM ?

JAM stands for ***Java Annotation Mapper*** is inspired by 
project **SELMA** (visit: http://www.selma-java.org/).

JAM library contains an Annotation Processor that generates effective Java code 
to handle the mapping from one object (or objects) to other at compile time. 
Result of this process is:
  * efficiently generated Java class 
  * very fast code in runtime 
  * without other additional dependencies at runtime (only jam-common.jar ~ 9.5 KB) 

## Why JAM mapper is good to use
JAM library:
   * significantly reduces developer's time
   * improvement quality of code
   * improvement speed of development
     * a lot of problems are resolved by mapper generator
   * mapper is generated during compilation
     * detected problem at compilation time
     * runtime is very fast 
   * solving a lot of often problems as:
     * problem with cyclic dependencies in runtime
     * problem with object instances
     * problem with shared context data (as cache of instances)
     * problem with different but compatible types between internal and external sources (WebServices,JAXB,...)
     * support for injection containers as CDI or Spring
    

## How to add it into project ?

First add library *jam-processor* as a *provided* dependency and *jam-common* as a *compile* dependency to your build.
```xml
<dependencies>
     <!-- 
     last version for JDK v 11+  is 0.9.18
     last version for JDK v 8-10 is 0.9.18-jdk8 
     -->
     <dependency>
         <groupId>sk.annotation.library.jam</groupId>
         <artifactId>jam-common</artifactId>
         <version>${jam.version}</version>
     </dependency>
     
     <dependency>
         <groupId>sk.annotation.library.jam</groupId>
         <artifactId>jam-processor</artifactId>
         <scope>provided</scope>
         <version>${jam.version}</version>
     </dependency>
</dependencies>
```

## How to create a mapper?
Define *Mapper* interface (or abstract class) describing the mapping you want. Follow example is with Spring support:

```java
@Mapper
@EnableSpring   // this is optional, generated interface is annotated for spring with @Component 
public interface SimpleMapper {
    
    // Imutable mapping
    OutBean map(InBean in);
    
    // Update graph
    OutBean update(InBean in, @Return OutBean out);
}
```

## How to use it?

Getting mapper instance directly:
```java
public class UsingMapper {

    public void main(String[] args) {
        SimpleMapper mapper = MapperUtil.getMapper(SimpleMapper.class);

        // example with immutable mapping
        OutBean res = mapper.map(in);
    }
}
```

Using mapper in Spring bean:
```java
@Component
public class AnySpringService {
    @Autowired
    private SimpleMapper mapper;

    public void example() {
        // example with immutable mapping
        OutBean res = mapper.map(in);
    
        // example with updating
        OutBean dest = dao.getById(42);
        OutBean res = mapper.update(in, dest);
        // res is the updated bean dest with in values
    }
}
```

## Configuration

Field mapping and ignoring is configured by `@MapperConfig` on a mapper method, on a mapper class or for a whole
package (applies to sub-packages too):

```java
@Mapper
@MapperConfig(
    fieldMapping = @FieldMapping(sTypes = Customer.class, s = "code", dTypes = CustomerDTO.class, d = "externalId"),
    fieldIgnore = @FieldIgnore(types = Customer.class, value = "id", ignored = IgnoreType.IGNORE_WRITE)
)
public interface CustomerMapper {
    CustomerDTO toDTO(Customer customer);
    Customer update(CustomerDTO dto, @Return Customer customer);
}
```

Package level configuration is declared either on `package-info.java` or on any class annotated with
`@JamPackageConfig` (the only option in Kotlin, which cannot annotate packages):

```java
@JamPackageConfig
@MapperConfig(fieldMapping = @FieldMapping(s = "code", d = "externalId"))
final class JamConfig {
}
```

Priority (the stronger configuration wins, also for the same destination field):
method > class > `@JamPackageConfig` > `package-info.java` > parent package.

Other features (see [docs/annotations.md](docs/annotations.md)):
  * `@Context` – values passed through the whole mapping to interceptors and converters
  * interceptors – `protected void any(Src src, Dst dst)` methods called after a `Src -> Dst` mapping
  * `@InstanceFactory` – provides the destination instance (e.g. loads an entity), fields are copied afterwards
  * generic update methods – `<T extends Dst> T update(Src src, T dst)` keeps the caller's subtype

## Kotlin

JAM works with Kotlin through **kapt** (Kotlin 2.x, JDK 11+). Mappers are Kotlin interfaces or abstract classes,
the generated mappers are Java classes.

Maven (`kotlin-maven-plugin`; `javac` has to run after `kotlinc` to compile the generated mappers):
```xml
<plugin>
    <groupId>org.jetbrains.kotlin</groupId>
    <artifactId>kotlin-maven-plugin</artifactId>
    <version>${kotlin.version}</version>
    <executions>
        <execution>
            <id>kapt</id>
            <goals><goal>kapt</goal></goals>
            <configuration>
                <annotationProcessorPaths>
                    <annotationProcessorPath>
                        <groupId>sk.annotation.library.jam</groupId>
                        <artifactId>jam-processor</artifactId>
                        <version>${jam.version}</version>
                    </annotationProcessorPath>
                </annotationProcessorPaths>
            </configuration>
        </execution>
        <execution>
            <id>compile</id>
            <goals><goal>compile</goal></goals>
        </execution>
    </executions>
</plugin>
```
A complete setup (including the `maven-compiler-plugin` executions) is in
[jam-tests/jam-tests-kotlin/pom.xml](jam-tests/jam-tests-kotlin/pom.xml).

Gradle:
```kotlin
plugins {
    kotlin("kapt") version "<kotlin version>"
}
dependencies {
    implementation("sk.annotation.library.jam:jam-common:<jam version>")
    kapt("sk.annotation.library.jam:jam-processor:<jam version>")
}
```

Example:
```kotlin
// Default values give the class a no-arg constructor, var properties get setters
data class CustomerDTO(var externalId: String? = null, var name: String? = null)

@JamPackageConfig
@MapperConfig(fieldMapping = [FieldMapping(s = ["code"], d = ["externalId"])])
object JamConfig

@Mapper
interface CustomerMapper {
    fun toDTO(customer: Customer): CustomerDTO
    fun update(dto: CustomerDTO?, customer: Customer?): Customer?
}

val dto = MapperUtil.getMapper(CustomerMapper::class.java).toDTO(customer)
```

Notes:
  * classes JAM creates need a no-arg constructor (default values for all constructor parameters) and `var` properties
  * an update clears and refills the target's collection; a read-only one (`emptyList()`, `listOf()`, …) is replaced

**Warning**: WEB, documentation, examples and new features are in progress.

Please, follow examples in jam-tests for learn features (Kotlin examples are in `jam-tests/jam-tests-kotlin`). 
