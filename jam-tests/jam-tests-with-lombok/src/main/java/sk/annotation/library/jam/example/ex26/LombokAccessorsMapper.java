package sk.annotation.library.jam.example.ex26;

import sk.annotation.library.jam.annotations.Mapper;

@Mapper
public abstract class LombokAccessorsMapper {
    public abstract TestDTO clone(TestDTO entity);

    public abstract TestDataDTO clone(TestDataDTO entity);

    public abstract TestFieldLevelDTO clone(TestFieldLevelDTO entity);

    public abstract TestDataDTO toData(TestDTO entity);

    public abstract TestDTO fromValue(TestValueDTO entity);
}
