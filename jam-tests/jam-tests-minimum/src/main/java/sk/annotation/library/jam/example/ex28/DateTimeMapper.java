package sk.annotation.library.jam.example.ex28;

import sk.annotation.library.jam.annotations.Mapper;

@Mapper
public interface DateTimeMapper {
    AppointmentDto toDto(Appointment appointment);

    Appointment toEntity(AppointmentDto dto);

    // Calendar and XMLGregorianCalendar are mutable: copied, not shared
    Appointment copy(Appointment appointment);
}
