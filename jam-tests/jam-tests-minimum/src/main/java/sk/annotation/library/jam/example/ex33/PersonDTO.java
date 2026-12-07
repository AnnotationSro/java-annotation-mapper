package sk.annotation.library.jam.example.ex33;

import java.util.List;

public class PersonDTO {
    private @Nullable String name;
    private @Nullable AddressDTO home;
    private @Nullable List<@Nullable AddressDTO> otherAddresses;
    private @Nullable String updatedBy;

    public @Nullable String getName() {
        return name;
    }

    public void setName(@Nullable String name) {
        this.name = name;
    }

    public @Nullable AddressDTO getHome() {
        return home;
    }

    public void setHome(@Nullable AddressDTO home) {
        this.home = home;
    }

    public @Nullable List<@Nullable AddressDTO> getOtherAddresses() {
        return otherAddresses;
    }

    public void setOtherAddresses(@Nullable List<@Nullable AddressDTO> otherAddresses) {
        this.otherAddresses = otherAddresses;
    }

    public @Nullable String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(@Nullable String updatedBy) {
        this.updatedBy = updatedBy;
    }
}
