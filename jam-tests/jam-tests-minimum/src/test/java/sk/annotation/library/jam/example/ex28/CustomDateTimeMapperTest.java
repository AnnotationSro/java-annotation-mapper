package sk.annotation.library.jam.example.ex28;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

public class CustomDateTimeMapperTest {
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final CustomDateTimeMapper mapper = MapperUtil.getMapper(CustomDateTimeMapper.class);

    @Test
    public void ownConversionReplacesDefault() {
        Appointment in = new Appointment();
        in.setCreated(Date.from(LocalDateTime.of(2026, 12, 7, 10, 15, 30).atZone(ZONE).toInstant()));
        in.setStart(LocalDateTime.of(2026, 12, 7, 10, 15, 30));

        AppointmentDto dto = mapper.toDto(in);

        // Default would keep the time 10:15:30
        assertEquals(LocalDate.of(2026, 12, 7).atStartOfDay(), dto.getCreated());
        // Other fields still use the default conversions
        assertEquals(Date.from(in.getStart().atZone(ZONE).toInstant()), dto.getStart());
    }

    @Test
    public void nullStaysNull() {
        AppointmentDto dto = mapper.toDto(new Appointment());

        assertNotNull(dto);
        assertNull(dto.getCreated());
    }
}
