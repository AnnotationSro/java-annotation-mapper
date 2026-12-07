package sk.annotation.library.jam.example.ex36

class OrderItemDTO {
    var id: Long? = null
    var product: String? = null
    var price: String? = null
    var loaded: Boolean = false
}

class OrderDTO {
    var id: Long? = null
    var status: String? = null
    var statusLabel: String? = null
    var editable: Boolean = false
    var items: MutableList<OrderItemDTO>? = null
}
