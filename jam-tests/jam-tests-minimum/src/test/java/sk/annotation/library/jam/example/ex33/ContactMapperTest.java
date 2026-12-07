package sk.annotation.library.jam.example.ex33;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ContactMapperTest {
    private final ContactMapper mapper = new ContactMapperJAMImpl();

    @Test
    public void passedInstanceIsUpdated() {
        CompanyContactDTO contact = new CompanyContactDTO();
        Person in = new Person();
        in.setName("Alice");

        assertSame(contact, mapper.update(in, contact));
        assertEquals("Alice", contact.getName());
    }

    @Test
    public void missingConstructorOfAbstractBoundThrows() {
        Person in = new Person();
        in.setName("Alice");

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> mapper.update(in, null));
        assertEquals("Missing constructor: " + ContactDTO.class.getName(), e.getMessage());
    }
}
