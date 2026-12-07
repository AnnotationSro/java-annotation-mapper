package sk.annotation.library.jam.example.ex27;

import sk.annotation.library.jam.annotations.Mapper;

// Default WARNINGS_ONLY: missing counterpart (internalNote, label) is a compiler note, missing getter/setter a warning
@Mapper
public interface CustomerMapper {
    CustomerDto toDto(Customer customer);
}
