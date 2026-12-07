package sk.annotation.library.jam.example.ex39

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import sk.annotation.library.jam.utils.MapperUtil

class ProductMapperTest {
    private val mapper = MapperUtil.getMapper(ProductMapper::class.java)

    private fun product() = Product(
        id = 5,
        name = "Chair",
        details = ProductDetails("Wooden chair", "Woodwork Ltd."),
        labels = mapOf("color" to listOf("brown", "white"), "size" to listOf("M")),
        channels = mutableSetOf(SalesChannel.SHOP, SalesChannel.ONLINE),
        owner = UserRef(9, "Alice"),
    )

    @Test
    fun nestedPathsAreFlattened() {
        val dto = mapper.toDTO(product())

        assertEquals(5L, dto.id)
        assertEquals("Chair", dto.name)
        assertEquals("Wooden chair", dto.description)
        assertEquals("Woodwork Ltd.", dto.manufacturer)
    }

    @Test
    fun typeScopedFieldMappingIsApplied() {
        val dto = mapper.toDTO(product())

        assertEquals(9L, dto.owner?.userId)
        assertEquals("Alice", dto.owner?.displayName)
    }

    @Test
    fun mapOfListsAndEnumSetAreCopied() {
        val source = product()
        val dto = mapper.toDTO(source)

        assertEquals(source.labels, dto.labels)
        assertNotSame(source.labels, dto.labels)
        assertNotSame(source.labels!!["color"], dto.labels!!["color"])
        assertEquals(setOf(SalesChannel.SHOP, SalesChannel.ONLINE), dto.channels)
    }

    @Test
    fun listWithNullableInput() {
        assertEquals(listOf("Chair"), mapper.toDTOs(listOf(product())).map { it.name })
    }

    @Test
    fun idIsNotWrittenBack() {
        val entity = Product(id = 1)
        val dto = mapper.toDTO(product()).apply { name = "Table"; description = "Oak table" }

        val result = mapper.update(dto, entity)

        assertSame(entity, result)
        assertEquals(1L, entity.id)
        assertEquals("Table", entity.name)
        assertEquals("Oak table", entity.details?.description)
        assertEquals(product().labels, entity.labels)
        assertEquals(setOf(SalesChannel.SHOP, SalesChannel.ONLINE), entity.channels)
        assertEquals("Alice", entity.owner?.display)
    }

    @Test
    fun newEntityHasNoId() {
        val created = mapper.update(mapper.toDTO(product()), null)

        assertNull(created?.id)
        assertEquals("Chair", created?.name)
    }

    @Test
    fun readOnlyCollectionInTargetIsReplaced() {
        val catalog = Catalog()

        mapper.update(CatalogDTO(listOf("Chair", "Table"), mapOf("Chair" to 2)), catalog)

        assertEquals(listOf("Chair", "Table"), catalog.productNames)
        assertEquals(mapOf("Chair" to 2), catalog.stock)
    }

    @Test
    fun mutableCollectionInTargetIsKept() {
        val names = mutableListOf("Old")
        val catalog = Catalog(names)

        mapper.update(CatalogDTO(listOf("Chair")), catalog)

        assertSame(names, catalog.productNames)
        assertEquals(listOf("Chair"), names)
    }
}
