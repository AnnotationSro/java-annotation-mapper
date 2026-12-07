package sk.annotation.library.jam.example.ex38

import sk.annotation.library.jam.annotations.FieldIgnore
import sk.annotation.library.jam.annotations.Mapper
import sk.annotation.library.jam.annotations.MapperConfig

@Mapper
abstract class PersonMapper {
    // Keeps the caller's subtype and its own state; a null target is created by the PersonDTO constructor
    abstract fun <T : PersonDTO> update(person: Person?, dto: T?): T?

    // Kotlin List<Address> of an open class is List<? extends Address> in Java
    abstract fun toDTOs(addresses: List<Address>): List<AddressDTO>
}

@Mapper
@MapperConfig(fieldIgnore = [FieldIgnore("home", "others")])
abstract class ContactMapper {
    abstract fun <T : ContactDTO> update(person: Person, contact: T?): T?

    // ContactDTO is abstract: JAM uses this method to create the instance
    protected fun createContact(): ContactDTO = CompanyContactDTO()
}
