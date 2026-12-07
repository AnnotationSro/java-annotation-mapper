package sk.annotation.library.jam.example.ex33;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

public class PersonMapperTest {
    private final PersonMapper mapper = new PersonMapperJAMImpl();

    @Test
    public void mapperIsResolvable() {
        assertNotNull(MapperUtil.getMapper(PersonMapper.class));
    }

    @Test
    public void passedSubtypeIsUpdatedInPlace() {
        EmployeeDTO employee = new EmployeeDTO();
        employee.setDepartment("IT");

        EmployeeDTO ret = mapper.update(person("Alice", address(1L, "Bratislava")), employee);

        assertSame(employee, ret);
        assertEquals("Alice", ret.getName());
        assertEquals("IT", ret.getDepartment());
        assertEquals("Bratislava", ret.getHome().getCity());
        assertNull(ret.getUpdatedBy());
    }

    @Test
    public void contextValueReachesInstanceFactoryAndInterceptor() {
        AddressDTO stored = new AddressDTO();
        stored.setId(1L);
        stored.setNote("verified");
        mapper.storedAddresses.put(1L, stored);
        Person in = person("Alice", address(1L, "Bratislava"));
        in.setOtherAddresses(Arrays.asList(address(2L, "Kosice"), null));

        EmployeeDTO ret = mapper.update(in, new EmployeeDTO(), "bob");

        assertEquals("bob", ret.getUpdatedBy());
        assertSame(stored, ret.getHome());
        assertEquals("Bratislava", stored.getCity());
        assertEquals("verified", stored.getNote());
        assertEquals("Kosice", ret.getOtherAddresses().get(0).getCity());
        assertNull(ret.getOtherAddresses().get(1));
        assertEquals(Arrays.asList("findAddress:1:bob", "findAddress:2:bob", "markUpdated:bob"), mapper.calls);
    }

    @Test
    public void nullContextValueIsAccepted() {
        EmployeeDTO ret = mapper.update(person("Alice", null), new EmployeeDTO(), null);

        assertEquals("Alice", ret.getName());
        assertNull(ret.getUpdatedBy());
        assertEquals(Arrays.asList("markUpdated:null"), mapper.calls);
    }

    @Test
    public void nullSourceReturnsPassedDestination() {
        EmployeeDTO employee = new EmployeeDTO();

        assertSame(employee, mapper.update(null, employee));
        assertSame(employee, mapper.update(null, employee, "bob"));
        assertTrue(mapper.calls.isEmpty());
    }

    @Test
    public void nullDestinationIsCreatedFromBound() {
        PersonDTO ret = mapper.update(person("Alice", address(1L, "Bratislava")), null, "bob");

        assertEquals(PersonDTO.class, ret.getClass());
        assertEquals("Alice", ret.getName());
        assertEquals("bob", ret.getUpdatedBy());
        assertEquals("Bratislava", ret.getHome().getCity());
    }

    private static Person person(String name, Address home) {
        Person person = new Person();
        person.setName(name);
        person.setHome(home);
        return person;
    }

    private static Address address(Long id, String city) {
        Address address = new Address();
        address.setId(id);
        address.setCity(city);
        return address;
    }
}
