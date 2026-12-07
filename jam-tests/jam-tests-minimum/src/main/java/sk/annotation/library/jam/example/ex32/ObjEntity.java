package sk.annotation.library.jam.example.ex32;

public class ObjEntity {
    private Long id;
    private String name;
    // Persistent state not present in the DTO, must survive the mapping of a loaded entity
    private Long version;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
