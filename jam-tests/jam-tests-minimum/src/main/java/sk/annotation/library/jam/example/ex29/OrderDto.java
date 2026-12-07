package sk.annotation.library.jam.example.ex29;

import java.util.List;

public class OrderDto {
    private List<ItemDto> items;
    private List<String> tag;

    public List<ItemDto> getItems() {
        return items;
    }

    public void setItems(List<ItemDto> items) {
        this.items = items;
    }

    public List<String> getTag() {
        return tag;
    }

    public void setTag(List<String> tag) {
        this.tag = tag;
    }
}
