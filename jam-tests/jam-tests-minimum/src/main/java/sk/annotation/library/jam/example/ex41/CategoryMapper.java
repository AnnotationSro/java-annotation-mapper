package sk.annotation.library.jam.example.ex41;

import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.annotations.Return;

// Parent <-> children references form a cyclic graph, also when an existing target is updated
@Mapper
public interface CategoryMapper {
    CategoryDTO toDTO(Category category);

    CategoryDTO update(Category category, @Return CategoryDTO dto);
}
