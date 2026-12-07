package sk.annotation.library.jam.example.ex35

import java.math.BigDecimal
import java.time.LocalDate

enum class Status { ACTIVE, BLOCKED }

// Default values for all parameters give data classes the no-arg constructor JAM needs
data class Address(
    var street: String? = null,
    var city: String? = null,
)

data class Customer(
    var id: Long? = null,
    var name: String = "",
    var age: Int = 0,
    var active: Boolean = false,
    var isVip: Boolean = false,
    var status: Status? = null,
    var balance: BigDecimal? = null,
    var birthDate: LocalDate? = null,
    var address: Address? = null,
    var tags: List<String> = emptyList(),
    var addresses: MutableList<Address> = mutableListOf(),
    var attributes: Map<String, String>? = null,
)
