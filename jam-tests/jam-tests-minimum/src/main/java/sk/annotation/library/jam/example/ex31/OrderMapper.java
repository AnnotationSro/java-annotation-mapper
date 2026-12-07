package sk.annotation.library.jam.example.ex31;

import sk.annotation.library.jam.annotations.Context;
import sk.annotation.library.jam.annotations.FieldIgnore;
import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.annotations.MapperConfig;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

// Context values carry data which is not part of the source object (language, current user, loader);
// generated methods pass them to interceptors and converters through nested objects and lists
@Mapper
@MapperConfig(fieldIgnore = @FieldIgnore({"statusLabel", "editable", "customer", "customerId", "createdBy"}))
public abstract class OrderMapper {
    public abstract OrderDTO toDTO(Order order);

    public abstract OrderDTO toDTO(Order order,
                                   @Context("locale") Locale locale,
                                   @Context("currentUser") String currentUser,
                                   @Context("customerLoader") CustomerLoader customerLoader);

    public abstract List<OrderDTO> toDTOs(List<Order> orders,
                                          @Context("locale") Locale locale,
                                          @Context("currentUser") String currentUser,
                                          @Context("customerLoader") CustomerLoader customerLoader);

    protected void translateStatus(Order order, OrderDTO dto, @Context("locale") Locale locale) {
        dto.setStatusLabel(StatusLabels.translate(order.getStatus(), locale));
    }

    protected void resolvePermissions(Order order, OrderDTO dto, @Context("currentUser") String currentUser) {
        dto.setEditable(currentUser != null && currentUser.equals(order.getCreatedBy()) && "NEW".equals(order.getStatus()));
    }

    // Without a loader only the reference (id) is filled
    protected void requestCustomer(Order order, OrderDTO dto, @Context("customerLoader") CustomerLoader customerLoader) {
        if (order.getCustomerId() == null) return;
        if (customerLoader != null) {
            customerLoader.request(order.getCustomerId(), dto::setCustomer);
        } else {
            CustomerDTO customer = new CustomerDTO();
            customer.setId(order.getCustomerId());
            dto.setCustomer(customer);
        }
    }

    // Converter with a context value (used for OrderItem.price)
    protected String formatPrice(BigDecimal price, @Context("locale") Locale locale) {
        if (price == null) return null;
        return String.format(locale == null ? Locale.ROOT : locale, "%.2f", price);
    }
}
