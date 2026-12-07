package sk.annotation.library.jam.example.ex30;

import sk.annotation.library.jam.annotations.Mapper;

import java.util.ArrayList;
import java.util.List;

@Mapper
public abstract class RowInterceptorMapper {
    public final List<String> calls = new ArrayList<>();

    public abstract List<String> toValues(List<Long> rows);

    public abstract OrderOut toOut(OrderIn in);

    protected void longToString(Long in, String value) {
        calls.add(in + "->" + value);
    }
}
