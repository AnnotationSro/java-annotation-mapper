package sk.annotation.library.jam.example.ex25;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

public class ExtendedCollectionsMapperTest {
    private final ExtendedCollectionsMapper mapper = MapperUtil.getMapper(ExtendedCollectionsMapper.class);

    @Test
    public void copyExtendedList() {
        ItemList in = new ItemList();
        in.add(item("a", 1));
        in.add(item("b", 2));

        ItemList out = mapper.copy(in);

        assertNotNull(out);
        assertSame(ItemList.class, out.getClass());
        assertNotSame(in, out);
        assertItemsCopied(in, out);
    }

    @Test
    public void extendedListToList() {
        ItemList in = new ItemList();
        in.add(item("a", 1));

        List<Item> out = mapper.toList(in);

        assertNotNull(out);
        assertItemsCopied(in, out);
    }

    @Test
    public void listToExtendedList() {
        List<Item> in = Arrays.asList(item("a", 1), item("b", 2));

        ItemList out = mapper.toItemList(in);

        assertNotNull(out);
        assertSame(ItemList.class, out.getClass());
        assertItemsCopied(in, out);
    }

    @Test
    public void copyLinkedList() {
        LinkedList<Item> in = new LinkedList<>(Arrays.asList(item("a", 1), item("b", 2)));

        LinkedList<Item> out = mapper.copyLinkedList(in);

        assertNotNull(out);
        assertSame(LinkedList.class, out.getClass());
        assertItemsCopied(in, out);
    }

    @Test
    public void copyTreeSet() {
        TreeSet<String> in = new TreeSet<>(Arrays.asList("b", "a", "c"));

        TreeSet<String> out = mapper.copyTreeSet(in);

        assertNotNull(out);
        assertSame(TreeSet.class, out.getClass());
        assertNotSame(in, out);
        assertEquals(Arrays.asList("a", "b", "c"), Arrays.asList(out.toArray()));
    }

    @Test
    public void nullInputs() {
        assertNull(mapper.copy(null));
        assertNull(mapper.toList(null));
        assertNull(mapper.toItemList(null));
        assertNull(mapper.copyLinkedList(null));
        assertNull(mapper.copyTreeSet(null));
    }

    private static void assertItemsCopied(List<Item> in, List<Item> out) {
        assertEquals(in.size(), out.size());
        for (int i = 0; i < in.size(); i++) {
            assertNotSame(in.get(i), out.get(i));
            assertEquals(in.get(i).getName(), out.get(i).getName());
            assertEquals(in.get(i).getAmount(), out.get(i).getAmount());
        }
    }

    private static Item item(String name, Integer amount) {
        Item item = new Item();
        item.setName(name);
        item.setAmount(amount);
        return item;
    }
}
