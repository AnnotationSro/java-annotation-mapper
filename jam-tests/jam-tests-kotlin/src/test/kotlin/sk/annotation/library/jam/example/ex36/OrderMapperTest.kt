package sk.annotation.library.jam.example.ex36

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import sk.annotation.library.jam.utils.MapperUtil
import java.math.BigDecimal
import java.util.*

class OrderMapperTest {
    private val mapper = MapperUtil.getMapper(OrderMapper::class.java)

    private fun order() = Order(
        id = 1,
        status = "NEW",
        createdBy = "alice",
        items = listOf(OrderItem(10, "Book", BigDecimal("12.5")), OrderItem(11, "Pen", BigDecimal("1"))),
    )

    @Test
    fun contextValuesReachInterceptorsAndConverters() {
        val dto = mapper.toDTO(order(), Locale.GERMAN, "alice")

        assertEquals("NEW", dto.status)
        assertEquals("Neu", dto.statusLabel)
        assertTrue(dto.editable)
        assertEquals(listOf("12,50", "1,00"), dto.items!!.map { it.price })
    }

    @Test
    fun nullContextValues() {
        val dto = mapper.toDTO(order(), null, null)

        assertEquals("NEW", dto.statusLabel)
        assertFalse(dto.editable)
        assertEquals(listOf("12.50", "1.00"), dto.items!!.map { it.price })
    }

    @Test
    fun contextIsPassedThroughLists() {
        val dtos = mapper.toDTOs(listOf(order(), order().copy(createdBy = "bob")), Locale.GERMAN, "bob")

        assertEquals(listOf(false, true), dtos.map { it.editable })
        assertEquals(listOf("Neu", "Neu"), dtos.map { it.statusLabel })
    }

    @Test
    fun instanceFactoryReusesStoredItem() {
        val mapper = MapperUtil.getMapper(OrderMapper::class.java)
        val stored = OrderItemDTO().apply { loaded = true }
        mapper.storedItems[10] = stored

        val dto = mapper.toDTO(order(), Locale.ROOT, "alice")
        mapper.storedItems.clear()

        assertSame(stored, dto.items!![0])
        assertEquals("Book", stored.product)
        assertTrue(stored.loaded)
        assertFalse(dto.items!![1].loaded)
    }

    @Test
    fun interfaceDefaultMethodIsUsedAsConverter() {
        val dto = MapperUtil.getMapper(LabelMapper::class.java).toDTO(OrderItem(1, "Book", BigDecimal("3.20")))

        assertEquals("EUR 3.20", dto.price)
        assertEquals("Book", dto.product)
    }
}
