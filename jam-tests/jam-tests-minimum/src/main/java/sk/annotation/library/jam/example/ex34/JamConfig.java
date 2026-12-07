package sk.annotation.library.jam.example.ex34;

import sk.annotation.library.jam.annotations.FieldMapping;
import sk.annotation.library.jam.annotations.JamPackageConfig;
import sk.annotation.library.jam.annotations.MapperConfig;

// Same effect as @MapperConfig on package-info.java; usable from Kotlin
@JamPackageConfig
@MapperConfig(fieldMapping = @FieldMapping(s = "code", d = "externalId"))
final class JamConfig {
    private JamConfig() {
    }
}
