package sk.annotation.library.jam.example.ex39

enum class SalesChannel { SHOP, ONLINE, PARTNER }

class UserRef(var id: Long? = null, var display: String? = null)

class ProductDetails(var description: String? = null, var manufacturer: String? = null)

// Entity-like class: open, with a database id which must never be overwritten from a DTO
open class Product(
    var id: Long? = null,
    var name: String? = null,
    var details: ProductDetails? = null,
    var labels: Map<String, List<String>>? = null,
    var channels: MutableSet<SalesChannel> = mutableSetOf(),
    var owner: UserRef? = null,
    var updatedFrom: String? = null,
)

// Kotlin read-only default: an update has to replace the collection, it cannot clear it
class Catalog(var productNames: List<String> = emptyList())

class CatalogDTO(var productNames: List<String>? = null)
