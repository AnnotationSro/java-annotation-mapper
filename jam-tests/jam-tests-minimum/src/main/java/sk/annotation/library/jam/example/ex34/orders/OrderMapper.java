package sk.annotation.library.jam.example.ex34.orders;

import sk.annotation.library.jam.annotations.Mapper;

// The @JamPackageConfig of the parent package applies here too
@Mapper
public interface OrderMapper {
    OrderDTO toDTO(Order order);
}
