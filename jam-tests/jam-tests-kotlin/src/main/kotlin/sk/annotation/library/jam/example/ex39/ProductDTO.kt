package sk.annotation.library.jam.example.ex39

class UserDTO(var userId: Long? = null, var displayName: String? = null)

class ProductDTO(
    var id: Long? = null,
    var name: String? = null,
    var description: String? = null,
    var manufacturer: String? = null,
    var labels: Map<String, List<String>>? = null,
    var channels: Set<SalesChannel>? = null,
    var owner: UserDTO? = null,
)
