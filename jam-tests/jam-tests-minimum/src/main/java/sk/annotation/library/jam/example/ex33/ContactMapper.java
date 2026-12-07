package sk.annotation.library.jam.example.ex33;

import sk.annotation.library.jam.annotations.FieldIgnore;
import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.annotations.MapperConfig;

// ContactDTO is abstract: JAM reports a warning and generates createInstance_ContactDTO() which throws
@Mapper
@MapperConfig(fieldIgnore = @FieldIgnore({"home", "otherAddresses"}))
public abstract class ContactMapper {
    public abstract <T extends ContactDTO> T update(Person in, T dto);
}
