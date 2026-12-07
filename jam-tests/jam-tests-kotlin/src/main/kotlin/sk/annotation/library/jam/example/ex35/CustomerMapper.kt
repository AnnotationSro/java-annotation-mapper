package sk.annotation.library.jam.example.ex35

import sk.annotation.library.jam.annotations.Mapper

@Mapper
interface CustomerMapper {
    fun toDTO(customer: Customer): CustomerDTO

    fun toDTO(customer: Customer?, dto: CustomerDTO?): CustomerDTO?

    fun toDTOs(customers: List<Customer>): List<CustomerDTO>

    fun toEntity(dto: CustomerDTO): Customer
}
