package sk.annotation.library.jam.example.ex39

import sk.annotation.library.jam.annotations.FieldIgnore
import sk.annotation.library.jam.annotations.FieldMapping
import sk.annotation.library.jam.annotations.Mapper
import sk.annotation.library.jam.annotations.MapperConfig
import sk.annotation.library.jam.annotations.enums.IgnoreType

// Class literals in type scoped configuration, nested paths flatten an embedded object
@Mapper
@MapperConfig(
    fieldMapping = [
        FieldMapping(
            sTypes = [Product::class], s = ["details.description", "details.manufacturer"],
            dTypes = [ProductDTO::class], d = ["description", "manufacturer"],
        ),
        FieldMapping(
            sTypes = [UserRef::class], s = ["id", "display"],
            dTypes = [UserDTO::class], d = ["userId", "displayName"],
        ),
    ],
    fieldIgnore = [
        FieldIgnore(types = [Product::class], value = ["id"], ignored = IgnoreType.IGNORE_WRITE),
        FieldIgnore(types = [Product::class], value = ["updatedFrom"]),
    ],
)
abstract class ProductMapper {
    abstract fun toDTO(product: Product): ProductDTO

    abstract fun toDTOs(products: List<Product>?): List<ProductDTO>

    abstract fun update(dto: ProductDTO?, product: Product?): Product?

    abstract fun update(dto: CatalogDTO, catalog: Catalog): Catalog
}
