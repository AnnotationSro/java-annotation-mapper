package sk.annotation.library.jam.example.ex37

import sk.annotation.library.jam.annotations.FieldIgnore
import sk.annotation.library.jam.annotations.FieldMapping
import sk.annotation.library.jam.annotations.JamPackageConfig
import sk.annotation.library.jam.annotations.MapperConfig

// Kotlin has no package-info.java; applies to this package and its sub-packages
@JamPackageConfig
@MapperConfig(
    fieldMapping = [FieldMapping(s = ["code"], d = ["externalId"])],
    fieldIgnore = [FieldIgnore("internalNote")],
)
object JamConfig
