package sk.annotation.library.jam.example.ex31;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class OrderMapperTest {
    private final OrderMapper mapper = MapperUtil.getMapper(OrderMapper.class);

    @Test
    public void fieldsAreCopiedAndContextDrivenFieldsAreFilled() {
        OrderDTO dto = mapper.toDTO(order(1L, "NEW", "alice", 10L), Locale.GERMAN, "alice", new CustomerLoader());

        assertEquals(Long.valueOf(1L), dto.getId());
        assertEquals("NEW", dto.getStatus());
        assertEquals("Neu", dto.getStatusLabel());
        assertTrue(dto.getEditable());
        assertEquals("book", dto.getItems().get(0).getProduct());
        assertEquals(Integer.valueOf(2), dto.getItems().get(0).getQuantity());
    }

    @Test
    public void localeContextDrivesInterceptorAndConverter() {
        Order order = order(1L, "SHIPPED", "alice", null);

        OrderDTO german = mapper.toDTO(order, Locale.GERMAN, null, null);
        OrderDTO english = mapper.toDTO(order, Locale.ENGLISH, null, null);

        assertEquals("Versandt", german.getStatusLabel());
        assertEquals("12,50", german.getItems().get(0).getPrice());
        assertEquals("SHIPPED", english.getStatusLabel());
        assertEquals("12.50", english.getItems().get(0).getPrice());
    }

    @Test
    public void currentUserContextDrivesPermissions() {
        assertTrue(mapper.toDTO(order(1L, "NEW", "alice", null), null, "alice", null).getEditable());
        assertFalse(mapper.toDTO(order(1L, "NEW", "alice", null), null, "bob", null).getEditable());
        assertFalse(mapper.toDTO(order(1L, "SHIPPED", "alice", null), null, "alice", null).getEditable());
    }

    @Test
    public void customersOfAllOrdersAreLoadedInOneBatch() {
        CustomerLoader loader = new CustomerLoader();
        List<OrderDTO> dtos = mapper.toDTOs(Arrays.asList(
                order(1L, "NEW", "alice", 10L),
                order(2L, "NEW", "bob", 20L),
                order(3L, "NEW", "alice", 10L)), Locale.ENGLISH, "alice", loader);

        assertNull(dtos.get(0).getCustomer());

        List<Set<Long>> batches = new ArrayList<>();
        loader.loadAll(ids -> {
            batches.add(new LinkedHashSet<>(ids));
            Map<Long, CustomerDTO> found = new HashMap<>();
            ids.forEach(id -> found.put(id, customer(id, "customer-" + id)));
            return found;
        });

        assertEquals(Collections.singletonList(new LinkedHashSet<>(Arrays.asList(10L, 20L))), batches);
        assertEquals("customer-10", dtos.get(0).getCustomer().getName());
        assertEquals("customer-20", dtos.get(1).getCustomer().getName());
        assertSame(dtos.get(0).getCustomer(), dtos.get(2).getCustomer());
        assertEquals(Arrays.asList(true, false, true), Arrays.asList(dtos.get(0).getEditable(), dtos.get(1).getEditable(), dtos.get(2).getEditable()));
    }

    @Test
    public void withoutContextValuesDefaultsAreUsed() {
        OrderDTO dto = mapper.toDTO(order(1L, "NEW", "alice", 10L));

        assertEquals("NEW", dto.getStatusLabel());
        assertFalse(dto.getEditable());
        assertEquals(Long.valueOf(10L), dto.getCustomer().getId());
        assertNull(dto.getCustomer().getName());
        assertEquals("12.50", dto.getItems().get(0).getPrice());
    }

    @Test
    public void contextValuesDoNotLeakIntoNextCall() {
        CustomerLoader loader = new CustomerLoader();
        mapper.toDTO(order(1L, "NEW", "alice", 10L), Locale.GERMAN, "alice", loader);

        OrderDTO dto = mapper.toDTO(order(2L, "NEW", "alice", 20L));

        assertEquals("NEW", dto.getStatusLabel());
        assertFalse(dto.getEditable());
        assertEquals(Collections.singleton(10L), loader.getRequestedIds());
    }

    private static Order order(Long id, String status, String createdBy, Long customerId) {
        OrderItem item = new OrderItem();
        item.setProduct("book");
        item.setQuantity(2);
        item.setPrice(new BigDecimal("12.5"));

        Order order = new Order();
        order.setId(id);
        order.setStatus(status);
        order.setCreatedBy(createdBy);
        order.setCustomerId(customerId);
        order.setItems(Collections.singletonList(item));
        return order;
    }

    private static CustomerDTO customer(Long id, String name) {
        CustomerDTO customer = new CustomerDTO();
        customer.setId(id);
        customer.setName(name);
        return customer;
    }
}
