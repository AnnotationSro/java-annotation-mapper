package sk.annotation.library.jam.example.ex32;

import java.util.HashMap;
import java.util.Map;

// In-memory stand-in for javax.persistence.EntityManager
public class EntityManager {
    private final Map<Object, Object> entities = new HashMap<>();

    public void persist(ObjEntity entity) {
        entities.put(entity.getId(), entity);
    }

    public <T> T find(Class<T> entityClass, Object primaryKey) {
        return entityClass.cast(entities.get(primaryKey));
    }
}
