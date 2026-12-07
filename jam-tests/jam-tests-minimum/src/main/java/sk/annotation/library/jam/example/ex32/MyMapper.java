package sk.annotation.library.jam.example.ex32;

import sk.annotation.library.jam.annotations.InstanceFactory;
import sk.annotation.library.jam.annotations.Mapper;

import java.util.List;

// Issue #20: the factory only finds / creates the entity, JAM copies the fields into it
@Mapper
public abstract class MyMapper {
    protected final EntityManager em = new EntityManager();

    public EntityManager getEntityManager() {
        return em;
    }

    public abstract ObjEntity toDbEntity(ObjDTO dto);

    public abstract List<ObjEntity> toDbEntities(List<ObjDTO> dtos);

    // null => JAM creates a new ObjEntity
    @InstanceFactory
    protected ObjEntity createOrFindEntityById(ObjDTO dto) {
        if (dto == null || dto.getId() == null) return null;
        return em.find(ObjEntity.class, dto.getId());
    }
}
