package sk.annotation.library.jam.example.ex36

import sk.annotation.library.jam.annotations.*
import java.math.BigDecimal
import java.util.*

@Mapper
@MapperConfig(fieldIgnore = [FieldIgnore("statusLabel", "editable", "createdBy", "loaded")])
abstract class OrderMapper {
    val storedItems = mutableMapOf<Long, OrderItemDTO>()

    abstract fun toDTO(order: Order, @Context("locale") locale: Locale?, @Context("user") user: String?): OrderDTO

    abstract fun toDTOs(orders: List<Order>, @Context("locale") locale: Locale?, @Context("user") user: String?): List<OrderDTO>

    protected fun translateStatus(order: Order, dto: OrderDTO, @Context("locale") locale: Locale?) {
        dto.statusLabel = if (locale?.language == "de" && order.status == "NEW") "Neu" else order.status
    }

    protected fun resolvePermissions(order: Order, dto: OrderDTO, @Context("user") user: String?) {
        dto.editable = user != null && user == order.createdBy
    }

    protected fun formatPrice(price: BigDecimal?, @Context("locale") locale: Locale?): String? =
        price?.let { String.format(locale ?: Locale.ROOT, "%.2f", it) }

    // Reuses an already loaded item instead of creating a new one
    @InstanceFactory
    protected fun findItem(item: OrderItem, @Context("user") user: String?): OrderItemDTO? =
        item.id?.let { storedItems[it] }
}
