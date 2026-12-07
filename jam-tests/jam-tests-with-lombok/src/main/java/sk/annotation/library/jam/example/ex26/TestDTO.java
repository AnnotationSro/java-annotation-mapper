package sk.annotation.library.jam.example.ex26;

import lombok.Getter;
import lombok.Setter;

// Lombok class-level @Setter/@Getter on private fields
@Setter
@Getter
public class TestDTO {
    private Long id;
    private String name;
    private boolean active;
}
