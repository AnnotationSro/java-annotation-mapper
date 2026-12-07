package sk.annotation.library.jam.example.ex35

import java.math.BigDecimal
import java.time.LocalDate

data class AddressDTO(
    var street: String? = null,
    var city: String? = null,
)

data class CustomerDTO(
    var id: Long? = null,
    var name: String = "",
    var age: Int = 0,
    var active: Boolean = false,
    var isVip: Boolean = false,
    var status: Status? = null,
    var balance: BigDecimal? = null,
    var birthDate: LocalDate? = null,
    var address: AddressDTO? = null,
    var tags: List<String> = emptyList(),
    var addresses: MutableList<AddressDTO> = mutableListOf(),
    var attributes: Map<String, String>? = null,
)
