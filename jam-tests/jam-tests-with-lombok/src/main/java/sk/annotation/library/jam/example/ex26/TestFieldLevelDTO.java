package sk.annotation.library.jam.example.ex26;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

public class TestFieldLevelDTO {
    @Getter @Setter
    private Long id;
    @Getter @Setter
    private String name;
    // Not public -> must not be mapped
    @Getter(AccessLevel.PROTECTED) @Setter(AccessLevel.PROTECTED)
    private String hidden;

    public String readHidden() {
        return hidden;
    }

    public void writeHidden(String hidden) {
        this.hidden = hidden;
    }
}
