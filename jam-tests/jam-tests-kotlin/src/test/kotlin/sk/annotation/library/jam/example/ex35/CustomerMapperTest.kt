package sk.annotation.library.jam.example.ex35

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import sk.annotation.library.jam.utils.MapperUtil
import java.math.BigDecimal
import java.time.LocalDate

class CustomerMapperTest {
    private val mapper = MapperUtil.getMapper(CustomerMapper::class.java)

    private fun customer() = Customer(
        id = 7,
        name = "Alice",
        age = 31,
        active = true,
        isVip = true,
        status = Status.BLOCKED,
        balance = BigDecimal("12.50"),
        birthDate = LocalDate.of(1990, 5, 17),
        address = Address("Main 1", "Bratislava"),
        tags = listOf("a", "b"),
        addresses = mutableListOf(Address("Second 2", "Kosice")),
        attributes = mapOf("k" to "v"),
    )

    @Test
    fun dataClassIsMapped() {
        val dto = mapper.toDTO(customer())

        val expected = CustomerDTO(
            id = 7,
            name = "Alice",
            age = 31,
            active = true,
            isVip = true,
            status = Status.BLOCKED,
            balance = BigDecimal("12.50"),
            birthDate = LocalDate.of(1990, 5, 17),
            address = AddressDTO("Main 1", "Bratislava"),
            tags = listOf("a", "b"),
            addresses = mutableListOf(AddressDTO("Second 2", "Kosice")),
            attributes = mapOf("k" to "v"),
        )
        assertEquals(expected, dto)
    }

    @Test
    fun collectionsAreCopied() {
        val source = customer()
        val dto = mapper.toDTO(source)

        assertNotSame(source.tags, dto.tags)
        assertNotSame(source.attributes, dto.attributes)
    }

    @Test
    fun nullablePropertiesStayNull() {
        val dto = mapper.toDTO(Customer(name = "Bob"))

        assertEquals("Bob", dto.name)
        assertNull(dto.id)
        assertNull(dto.status)
        assertNull(dto.address)
        assertNull(dto.attributes)
    }

    @Test
    fun existingInstanceIsUpdated() {
        val target = CustomerDTO(name = "old", age = 1)

        val result = mapper.toDTO(customer(), target)

        assertSame(target, result)
        assertEquals("Alice", target.name)
        assertEquals(31, target.age)
        assertEquals(AddressDTO("Main 1", "Bratislava"), target.address)
    }

    @Test
    fun nullSourceKeepsTarget() {
        val target = CustomerDTO(name = "old")

        assertSame(target, mapper.toDTO(null, target))
        assertEquals(CustomerDTO(name = "old"), target)
    }

    @Test
    fun listIsMapped() {
        val dtos = mapper.toDTOs(listOf(customer(), Customer(name = "Bob")))

        assertEquals(listOf("Alice", "Bob"), dtos.map { it.name })
    }

    @Test
    fun mappingBackToEntity() {
        val source = customer()

        assertEquals(source, mapper.toEntity(mapper.toDTO(source)))
    }
}
