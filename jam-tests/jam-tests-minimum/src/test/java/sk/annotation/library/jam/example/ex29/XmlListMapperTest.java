package sk.annotation.library.jam.example.ex29;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class XmlListMapperTest {
    private final XmlListMapper mapper = MapperUtil.getMapper(XmlListMapper.class);

    @Test
    public void xmlToDto() {
        OrderXml in = new OrderXml();
        in.setItems(new OrderXml.Items());
        in.getItems().getItem().add(itemXml("a", 1));
        in.getItems().getItem().add(itemXml("b", 2));
        in.getTag().add("t1");

        OrderDto out = mapper.toDto(in);

        assertEquals(2, out.getItems().size());
        assertEquals("a", out.getItems().get(0).getName());
        assertEquals(Integer.valueOf(2), out.getItems().get(1).getAmount());
        assertEquals(Collections.singletonList("t1"), out.getTag());
    }

    @Test
    public void xmlToDtoWithoutWrapper() {
        OrderDto out = mapper.toDto(new OrderXml());

        assertNull(out.getItems());
        assertEquals(Collections.emptyList(), out.getTag());
    }

    @Test
    public void dtoToXml() {
        OrderDto in = new OrderDto();
        in.setItems(Arrays.asList(itemDto("a", 1), itemDto("b", 2)));
        in.setTag(Arrays.asList("t1", "t2"));

        OrderXml out = mapper.toXml(in);

        assertNotNull(out.getItems());
        List<ItemXml> items = out.getItems().getItem();
        assertEquals(2, items.size());
        assertEquals("b", items.get(1).getName());
        assertEquals(Integer.valueOf(1), items.get(0).getAmount());
        assertEquals(Arrays.asList("t1", "t2"), out.getTag());
    }

    @Test
    public void dtoToXmlWithNullLists() {
        OrderXml out = mapper.toXml(new OrderDto());

        assertNull(out.getItems());
        assertTrue(out.getTag().isEmpty());
    }

    @Test
    public void updateXmlReplacesLiveListContent() {
        OrderXml out = new OrderXml();
        List<String> liveTags = out.getTag();
        liveTags.add("old");

        OrderDto in = new OrderDto();
        in.setTag(Arrays.asList("new1", "new2"));

        assertSame(out, mapper.updateXml(in, out));
        assertSame(liveTags, out.getTag());
        assertEquals(Arrays.asList("new1", "new2"), out.getTag());
    }

    @Test
    public void unwrapAndWrap() {
        OrderXml.Items items = mapper.wrap(new ArrayList<>(Arrays.asList(itemDto("a", 1), itemDto("b", 2))));
        assertEquals(2, items.getItem().size());
        assertEquals("a", items.getItem().get(0).getName());

        List<ItemDto> list = mapper.unwrap(items);
        assertEquals(2, list.size());
        assertEquals("b", list.get(1).getName());
    }

    @Test
    public void arrays() {
        OrderXml.Items items = mapper.wrapArray(new ItemDto[]{itemDto("a", 1)});
        assertEquals("a", items.getItem().get(0).getName());

        ItemDto[] array = mapper.unwrapToArray(items);
        assertEquals(1, array.length);
        assertEquals(Integer.valueOf(1), array[0].getAmount());
    }

    @Test
    public void nullInputs() {
        assertNull(mapper.toDto(null));
        assertNull(mapper.toXml(null));
        assertNull(mapper.unwrap(null));
        assertNull(mapper.wrap(null));
        assertNull(mapper.unwrapToArray(null));
        assertNull(mapper.wrapArray(null));
    }

    private static ItemXml itemXml(String name, int amount) {
        ItemXml item = new ItemXml();
        item.setName(name);
        item.setAmount(amount);
        return item;
    }

    private static ItemDto itemDto(String name, int amount) {
        ItemDto item = new ItemDto();
        item.setName(name);
        item.setAmount(amount);
        return item;
    }
}
