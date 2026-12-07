package sk.annotation.library.jam.example.ex30;

import java.util.List;

public class OrderOut {
    private String id;
    private List<String> itemIds;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public List<String> getItemIds() {
        return itemIds;
    }

    public void setItemIds(List<String> itemIds) {
        this.itemIds = itemIds;
    }
}
