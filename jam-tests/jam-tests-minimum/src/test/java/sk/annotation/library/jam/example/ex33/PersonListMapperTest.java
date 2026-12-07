package sk.annotation.library.jam.example.ex33;

import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

public class PersonListMapperTest {
    private final PersonListMapper mapper = new PersonListMapperJAMImpl();

    @Test
    public void listAndPlainMethodWork() {
        List<? extends PersonDTO> dtos = mapper.toDTOs(Collections.singletonList(person("Alice")));

        assertEquals("Alice", dtos.get(0).getName());
        assertEquals("Bob", mapper.toDTO(person("Bob")).getName());
    }

    @Test
    public void genericMethodDeclaredLaterUpdatesPassedSubtype() {
        EmployeeDTO employee = new EmployeeDTO();
        employee.setDepartment("IT");

        EmployeeDTO ret = mapper.update(person("Alice"), employee);

        assertSame(employee, ret);
        assertEquals("Alice", ret.getName());
        assertEquals("IT", ret.getDepartment());
    }

    @Test
    public void genericMethodDeclaredLaterCreatesMissingTarget() {
        PersonDTO ret = mapper.update(person("Alice"), null);

        assertEquals(PersonDTO.class, ret.getClass());
        assertEquals("Alice", ret.getName());
    }

    private static Person person(String name) {
        Person person = new Person();
        person.setName(name);
        return person;
    }
}
