package sk.annotation.library.jam.example.ex33;

public abstract class ContactDTO {
    private @Nullable String name;

    public @Nullable String getName() {
        return name;
    }

    public void setName(@Nullable String name) {
        this.name = name;
    }
}
