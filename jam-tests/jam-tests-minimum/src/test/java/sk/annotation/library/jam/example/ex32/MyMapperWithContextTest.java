package sk.annotation.library.jam.example.ex32;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MyMapperWithContextTest {
    private MyMapperWithContext mapper;
    private ObjEntity stored;

    @BeforeEach
    public void setUp() {
        mapper = new MyMapperWithContextJAMImpl();
        stored = new ObjEntity();
        stored.setId(1L);
        stored.setName("old");
        stored.setVersion(7L);
        mapper.getEntityManager().persist(stored);
    }

    @Test
    public void contextIsPassedToFactory() {
        ObjEntity out = mapper.toDbEntity(dto(1L, "new"), "ctx-1");

        assertSame(stored, out);
        assertEquals("new", out.getName());
        assertEquals(Long.valueOf(7L), out.getVersion());
        assertEquals(Arrays.<Object>asList("ctx-1"), mapper.factoryContexts);
    }

    @Test
    public void newEntityIsCreatedWhenFactoryReturnsNull() {
        ObjEntity out = mapper.toDbEntity(dto(null, "created"), "ctx-2");

        assertNotSame(stored, out);
        assertEquals("created", out.getName());
        assertEquals(Arrays.<Object>asList("ctx-2"), mapper.factoryContexts);
    }

    @Test
    public void contextIsPassedToFactoryForEveryListItem() {
        List<ObjEntity> out = mapper.toDbEntities(Arrays.asList(dto(1L, "a"), dto(null, "b")), "ctx-3");

        assertEquals(2, out.size());
        assertSame(stored, out.get(0));
        assertEquals("b", out.get(1).getName());
        assertEquals(Arrays.<Object>asList("ctx-3", "ctx-3"), mapper.factoryContexts);
    }

    private static ObjDTO dto(Long id, String name) {
        ObjDTO dto = new ObjDTO();
        dto.setId(id);
        dto.setName(name);
        return dto;
    }
}
