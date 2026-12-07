package sk.annotation.library.jam.example.ex28;

import sk.annotation.library.jam.annotations.Mapper;

@Mapper
public interface DateTimeTextMapper {
    TypedValues parse(TextValues text);

    TextValues format(TypedValues values);
}
