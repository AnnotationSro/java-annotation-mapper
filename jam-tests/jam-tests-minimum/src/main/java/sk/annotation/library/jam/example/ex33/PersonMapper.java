package sk.annotation.library.jam.example.ex33;

import sk.annotation.library.jam.annotations.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Generic update methods keep the caller's subtype (e.g. EmployeeDTO) and its own state
@Mapper
@MapperConfig(fieldIgnore = @FieldIgnore({"updatedBy", "note"}))
public abstract class PersonMapper {
    public final Map<Long, AddressDTO> storedAddresses = new HashMap<>();
    public final List<String> calls = new ArrayList<>();

    public abstract <T extends PersonDTO> T update(Person in, T dto);

    public abstract <T extends PersonDTO> @Nullable T update(@Nullable Person in, @Nullable T dto,
                                                             @Context("editor") @Nullable String editor);

    // Reuses an already known address instead of creating a new one
    @InstanceFactory
    protected @Nullable AddressDTO findAddress(@Nullable Address in, @Context("editor") @Nullable String editor) {
        calls.add("findAddress:" + in.getId() + ":" + editor);
        return storedAddresses.get(in.getId());
    }

    protected void markUpdated(@Nullable Person in, @Nullable PersonDTO dto, @Context("editor") @Nullable String editor) {
        calls.add("markUpdated:" + editor);
        dto.setUpdatedBy(editor);
    }
}
