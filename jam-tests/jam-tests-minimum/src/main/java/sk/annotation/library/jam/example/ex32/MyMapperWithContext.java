package sk.annotation.library.jam.example.ex32;

import sk.annotation.library.jam.annotations.Context;
import sk.annotation.library.jam.annotations.InstanceFactory;
import sk.annotation.library.jam.annotations.Mapper;

import java.util.ArrayList;
import java.util.List;

@Mapper
public abstract class MyMapperWithContext {
    protected final EntityManager em = new EntityManager();
    public final List<Object> factoryContexts = new ArrayList<>();

    public EntityManager getEntityManager() {
        return em;
    }

    public abstract ObjEntity toDbEntity(ObjDTO dto, @Context("test") Object test);

    public abstract List<ObjEntity> toDbEntities(List<ObjDTO> dtos, @Context("test") Object test);

    @InstanceFactory
    protected ObjEntity createOrFindEntityById(ObjDTO dto, @Context("test") Object test) {
        factoryContexts.add(test);
        if (dto == null || dto.getId() == null) return null;
        return em.find(ObjEntity.class, dto.getId());
    }
}
