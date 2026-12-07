package sk.annotation.library.jam.example.ex32;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MyMapperTest {
    private MyMapper mapper;
    private ObjEntity stored;

    @BeforeEach
    public void setUp() {
        mapper = new MyMapperJAMImpl();
        stored = new ObjEntity();
        stored.setId(1L);
        stored.setName("old");
        stored.setVersion(7L);
        mapper.getEntityManager().persist(stored);
    }

    @Test
    public void mapperIsResolvable() {
        assertNotNull(MapperUtil.getMapper(MyMapper.class));
    }

    @Test
    public void existingEntityIsLoadedAndUpdated() {
        ObjEntity out = mapper.toDbEntity(dto(1L, "new"));

        assertSame(stored, out);
        assertEquals("new", out.getName());
        assertEquals(Long.valueOf(7L), out.getVersion());
    }

    @Test
    public void newEntityIsCreatedWithoutId() {
        ObjEntity out = mapper.toDbEntity(dto(null, "created"));

        assertNotSame(stored, out);
        assertNull(out.getId());
        assertEquals("created", out.getName());
        assertNull(out.getVersion());
    }

    @Test
    public void newEntityIsCreatedForUnknownId() {
        ObjEntity out = mapper.toDbEntity(dto(2L, "unknown"));

        assertNotSame(stored, out);
        assertEquals(Long.valueOf(2L), out.getId());
        assertEquals("unknown", out.getName());
    }

    @Test
    public void factoryIsUsedForEveryListItem() {
        List<ObjEntity> out = mapper.toDbEntities(Arrays.asList(dto(1L, "a"), dto(null, "b")));

        assertEquals(2, out.size());
        assertSame(stored, out.get(0));
        assertEquals("a", stored.getName());
        assertNotSame(stored, out.get(1));
        assertEquals("b", out.get(1).getName());
    }

    @Test
    public void nullInput() {
        assertNull(mapper.toDbEntity(null));
        assertNull(mapper.toDbEntities(null));
    }

    private static ObjDTO dto(Long id, String name) {
        ObjDTO dto = new ObjDTO();
        dto.setId(id);
        dto.setName(name);
        return dto;
    }
}
