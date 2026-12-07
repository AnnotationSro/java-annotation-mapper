package sk.annotation.library.jam.example.ex25;

import sk.annotation.library.jam.annotations.Mapper;

import java.util.LinkedList;
import java.util.List;
import java.util.TreeSet;

@Mapper
public interface ExtendedCollectionsMapper {
    ItemList copy(ItemList in);

    List<Item> toList(ItemList in);

    ItemList toItemList(List<Item> in);

    // No (int) capacity constructor in LinkedList / TreeSet
    LinkedList<Item> copyLinkedList(LinkedList<Item> in);

    TreeSet<String> copyTreeSet(TreeSet<String> in);
}
