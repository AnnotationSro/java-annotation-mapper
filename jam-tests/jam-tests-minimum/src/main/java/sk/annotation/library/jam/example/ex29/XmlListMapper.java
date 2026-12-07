package sk.annotation.library.jam.example.ex29;

import sk.annotation.library.jam.annotations.Mapper;
import sk.annotation.library.jam.annotations.Return;

import java.util.List;

@Mapper
public interface XmlListMapper {
    OrderDto toDto(OrderXml in);

    OrderXml toXml(OrderDto in);

    OrderXml updateXml(OrderDto in, @Return OrderXml out);

    List<ItemDto> unwrap(OrderXml.Items in);

    OrderXml.Items wrap(List<ItemDto> in);

    ItemDto[] unwrapToArray(OrderXml.Items in);

    OrderXml.Items wrapArray(ItemDto[] in);
}
