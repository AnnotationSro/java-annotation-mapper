package sk.annotation.library.jam.example.ex34;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.example.ex34.orders.Order;
import sk.annotation.library.jam.example.ex34.orders.OrderDTO;
import sk.annotation.library.jam.example.ex34.orders.OrderMapper;
import sk.annotation.library.jam.utils.MapperUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PackageConfigTest {

    @Test
    public void packageConfigClassAppliesToItsPackage() {
        Customer customer = new Customer();
        customer.setCode("C-1");
        customer.setLegacyCode("OLD-1");
        customer.setName("Alice");

        CustomerDTO dto = MapperUtil.getMapper(CustomerMapper.class).toDTO(customer);

        assertEquals("C-1", dto.getExternalId());
        assertEquals("Alice", dto.getName());
    }

    @Test
    public void packageConfigClassAppliesToSubPackages() {
        Order order = new Order();
        order.setCode("O-1");
        order.setLegacyCode("OLD-2");
        order.setQuantity(3);

        OrderDTO dto = MapperUtil.getMapper(OrderMapper.class).toDTO(order);

        assertEquals("O-1", dto.getExternalId());
        assertEquals(Integer.valueOf(3), dto.getQuantity());
    }
}
