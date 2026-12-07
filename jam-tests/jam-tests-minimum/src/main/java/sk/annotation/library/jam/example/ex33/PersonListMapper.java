package sk.annotation.library.jam.example.ex33;

import sk.annotation.library.jam.annotations.FieldIgnore;
import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.annotations.MapperConfig;

import java.util.List;

// The list method is declared first, so the shared Person -> PersonDTO method is not generic
@Mapper
@MapperConfig(fieldIgnore = @FieldIgnore({"updatedBy", "note"}))
public abstract class PersonListMapper {
    public abstract List<? extends PersonDTO> toDTOs(List<? extends Person> persons);

    public abstract PersonDTO toDTO(Person person);

    public abstract <T extends PersonDTO> T update(Person in, T dto);
}
