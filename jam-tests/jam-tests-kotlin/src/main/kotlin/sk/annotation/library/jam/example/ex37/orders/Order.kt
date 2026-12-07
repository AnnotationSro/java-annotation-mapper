package sk.annotation.library.jam.example.ex37.orders

import sk.annotation.library.jam.annotations.FieldMapping
import sk.annotation.library.jam.annotations.Mapper
import sk.annotation.library.jam.annotations.MapperConfig

data class Order(var code: String? = null, var quantity: Int = 0, var internalNote: String? = null, var ref: String? = null)

data class OrderDTO(var externalId: String? = null, var count: Int = 0, var internalNote: String? = null, var ref: String? = null)

// Combined with the parent package configuration
@Mapper
@MapperConfig(fieldMapping = [FieldMapping(s = ["quantity"], d = ["count"])])
abstract class OrderMapper {
    abstract fun toDTO(order: Order): OrderDTO
}
