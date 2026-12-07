package sk.annotation.library.jam.example.ex34.orders;

public class OrderDTO {
    private String externalId;
    private Integer quantity;

    public String getExternalId() {
        return externalId;
    }

    public void setExternalId(String externalId) {
        this.externalId = externalId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }
}
