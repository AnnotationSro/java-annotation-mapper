package sk.annotation.library.jam.example.ex33;

import java.util.List;

public class Person {
    private @Nullable String name;
    private @Nullable Address home;
    private @Nullable List<@Nullable Address> otherAddresses;

    public @Nullable String getName() {
        return name;
    }

    public void setName(@Nullable String name) {
        this.name = name;
    }

    public @Nullable Address getHome() {
        return home;
    }

    public void setHome(@Nullable Address home) {
        this.home = home;
    }

    public @Nullable List<@Nullable Address> getOtherAddresses() {
        return otherAddresses;
    }

    public void setOtherAddresses(@Nullable List<@Nullable Address> otherAddresses) {
        this.otherAddresses = otherAddresses;
    }
}
