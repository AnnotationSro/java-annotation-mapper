package sk.annotation.library.jam.example.ex36

import sk.annotation.library.jam.annotations.Mapper
import java.math.BigDecimal

// Interface functions with a body are Java default methods and act as converters
@Mapper
interface LabelMapper {
    fun toDTO(item: OrderItem): OrderItemDTO

    fun formatPrice(price: BigDecimal?): String? = price?.let { "EUR " + it.toPlainString() }
}
