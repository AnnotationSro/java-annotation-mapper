package sk.annotation.library.jam.example.ex35;

import lombok.Getter;
import lombok.Setter;

// Issue #35: class-level @Setter/@Getter, private fields
@Setter
@Getter
public class TestDTO {
    private Long id;
    private String name;
    private boolean active;
}
