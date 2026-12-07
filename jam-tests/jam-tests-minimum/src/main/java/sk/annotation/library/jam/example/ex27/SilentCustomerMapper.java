package sk.annotation.library.jam.example.ex27;

import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.annotations.enums.ConfigErrorReporting;

// COMPILATION_ERROR would fail the build with an error on this mapper instead
@Mapper(defaultErrorConfig = ConfigErrorReporting.NO_REPORT)
public interface SilentCustomerMapper {
    CustomerDto toDto(Customer customer);
}
