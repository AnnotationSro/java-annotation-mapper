package sk.annotation.library.jam.example.ex37

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import sk.annotation.library.jam.example.ex37.orders.Order
import sk.annotation.library.jam.example.ex37.orders.OrderDTO
import sk.annotation.library.jam.example.ex37.orders.OrderMapper
import sk.annotation.library.jam.utils.MapperUtil

class PackageConfigTest {

    @Test
    fun packageConfigObjectAppliesToItsPackage() {
        val dto = MapperUtil.getMapper(CustomerMapper::class.java).toDTO(Customer("C-1", "Alice", "secret"))

        assertEquals(CustomerDTO("C-1", "Alice", null), dto)
    }

    @Test
    fun packageConfigObjectAppliesToSubPackagesAndCombinesWithMapperConfig() {
        val dto = MapperUtil.getMapper(OrderMapper::class.java).toDTO(Order("O-1", 3, "secret", "R-1"))

        assertEquals(OrderDTO("O-1", 3, null, "R-1"), dto)
        assertNull(dto.internalNote)
    }
}
