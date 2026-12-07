package sk.annotation.library.jam.example.ex36

import java.math.BigDecimal

data class OrderItem(
    var id: Long? = null,
    var product: String? = null,
    var price: BigDecimal? = null,
)

data class Order(
    var id: Long? = null,
    var status: String? = null,
    var createdBy: String? = null,
    var items: List<OrderItem> = emptyList(),
)
