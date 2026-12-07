package sk.annotation.library.jam.example.ex28;

import sk.annotation.library.jam.annotations.Mapper;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Mapper
public interface CustomDateTimeMapper {
    AppointmentDto toDto(Appointment appointment);

    // Own conversion is used instead of the generated default Date -> LocalDateTime
    default LocalDateTime startOfDay(Date value) {
        return value == null ? null : value.toInstant().atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay();
    }
}
