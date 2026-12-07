package sk.annotation.library.jam.example.ex35;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import static org.junit.jupiter.api.Assertions.*;

public class LombokAccessorsMapperTest {
    private final LombokAccessorsMapper mapper = MapperUtil.getMapper(LombokAccessorsMapper.class);

    @Test
    public void testClassLevelGetterSetter() {
        TestDTO in = new TestDTO();
        in.setId(35L);
        in.setName("name");
        in.setActive(true);

        TestDTO out = mapper.clone(in);

        assertNotNull(out);
        assertNotSame(in, out);
        assertEquals(in.getId(), out.getId());
        assertEquals(in.getName(), out.getName());
        assertEquals(in.isActive(), out.isActive());
    }

    @Test
    public void testData() {
        TestDataDTO in = new TestDataDTO();
        in.setId(35L);
        in.setName("name");
        in.setActive(true);

        TestDataDTO out = mapper.clone(in);

        assertNotNull(out);
        assertNotSame(in, out);
        assertEquals(in, out);
    }

    @Test
    public void testFieldLevelGetterSetter() {
        TestFieldLevelDTO in = new TestFieldLevelDTO();
        in.setId(35L);
        in.setName("name");
        in.writeHidden("hidden");

        TestFieldLevelDTO out = mapper.clone(in);

        assertNotNull(out);
        assertEquals(in.getId(), out.getId());
        assertEquals(in.getName(), out.getName());
        assertNull(out.readHidden());
    }

    @Test
    public void testGetterSetterToData() {
        TestDTO in = new TestDTO();
        in.setId(35L);
        in.setName("name");
        in.setActive(true);

        TestDataDTO out = mapper.toData(in);

        assertNotNull(out);
        assertEquals(in.getId(), out.getId());
        assertEquals(in.getName(), out.getName());
        assertEquals(in.isActive(), out.isActive());
    }

    @Test
    public void testValueGetters() {
        TestValueDTO in = new TestValueDTO(35L, "name", true);

        TestDTO out = mapper.fromValue(in);

        assertNotNull(out);
        assertEquals(in.getId(), out.getId());
        assertEquals(in.getName(), out.getName());
        assertEquals(in.isActive(), out.isActive());
    }
}
