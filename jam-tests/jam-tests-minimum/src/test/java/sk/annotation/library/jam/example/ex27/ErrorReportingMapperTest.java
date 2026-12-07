package sk.annotation.library.jam.example.ex27;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Error reporting affects only compiler output: mappers with unmappable fields still compile
 * and map all mappable fields. Compiler diagnostics are verified by ErrorReportingCompileTest in jam-processor.
 */
public class ErrorReportingMapperTest {

    @Test
    public void mapperWithWarningsMapsAvailableFields() {
        assertMapsAvailableFields(MapperUtil.getMapper(CustomerMapper.class).toDto(customer()));
    }

    @Test
    public void silentMapperMapsAvailableFields() {
        assertMapsAvailableFields(MapperUtil.getMapper(SilentCustomerMapper.class).toDto(customer()));
    }

    private static void assertMapsAvailableFields(CustomerDto dto) {
        assertNotNull(dto);
        assertEquals(Long.valueOf(7L), dto.getId());
        assertEquals("Alice", dto.getName());
        // Unmappable destination field is left untouched
        assertEquals("default", dto.getLabel());
    }

    private static Customer customer() {
        Customer customer = new Customer();
        customer.setId(7L);
        customer.setName("Alice");
        customer.setInternalNote("not mapped");
        return customer;
    }
}
