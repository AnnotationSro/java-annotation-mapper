package sk.annotation.library.jam.example.ex34;

import sk.annotation.library.jam.annotations.Mapper;

@Mapper
public interface CustomerMapper {
    CustomerDTO toDTO(Customer customer);
}
