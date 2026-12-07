package sk.annotation.library.jam.example.ex30;

import java.util.List;

public class OrderIn {
    private Long id;
    private List<Long> itemIds;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public List<Long> getItemIds() {
        return itemIds;
    }

    public void setItemIds(List<Long> itemIds) {
        this.itemIds = itemIds;
    }
}
