package sk.annotation.library.jam.example.ex37

import sk.annotation.library.jam.annotations.Mapper

data class Customer(var code: String? = null, var name: String? = null, var internalNote: String? = null)

data class CustomerDTO(var externalId: String? = null, var name: String? = null, var internalNote: String? = null)

@Mapper
interface CustomerMapper {
    fun toDTO(customer: Customer): CustomerDTO
}
