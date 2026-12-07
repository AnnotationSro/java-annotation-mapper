package sk.annotation.library.jam.example.ex28;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import javax.xml.datatype.DatatypeFactory;
import java.sql.Timestamp;
import java.time.*;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.TimeZone;

import static org.junit.jupiter.api.Assertions.*;

public class DateTimeMapperTest {
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final DateTimeMapper mapper = MapperUtil.getMapper(DateTimeMapper.class);

    @Test
    public void toDtoConvertsEveryType() throws Exception {
        Appointment in = appointment();

        AppointmentDto dto = mapper.toDto(in);

        assertEquals(in.getCreated().toInstant().atZone(ZONE).toLocalDateTime(), dto.getCreated());
        assertEquals(Date.from(in.getStart().atZone(ZONE).toInstant()), dto.getStart());
        assertEquals(in.getModified().toInstant(), dto.getModified().toInstant());
        assertEquals(ZONE, dto.getModified().getZone());
        assertEquals(LocalDate.of(2026, 12, 7), dto.getXmlDay());
        assertEquals(LocalDate.of(2026, 12, 24), dto.getDay());
        // Timestamp keeps nanoseconds
        assertEquals(in.getStamp().toInstant(), dto.getStamp());
        assertEquals(123456789, dto.getStamp().getNano());
        assertEquals("10:15:30", dto.getAt());
        assertEquals("2026-12-07T09:15:30Z", dto.getInstant());
        assertEquals("2026-12", dto.getPeriod());
    }

    @Test
    public void toEntityRestoresValues() throws Exception {
        Appointment in = appointment();

        Appointment out = mapper.toEntity(mapper.toDto(in));

        assertEquals(in.getCreated(), out.getCreated());
        assertEquals(in.getStart(), out.getStart());
        assertEquals(in.getModified().getTimeInMillis(), out.getModified().getTimeInMillis());
        // LocalDate keeps the XML Schema type xs:date
        assertEquals("2026-12-07", out.getXmlDay().toXMLFormat());
        assertEquals("2026-12-24", out.getDay());
        assertEquals(in.getStamp(), out.getStamp());
        assertEquals(in.getAt(), out.getAt());
        assertEquals(in.getInstant(), out.getInstant());
        assertEquals(in.getPeriod(), out.getPeriod());
    }

    @Test
    public void copyCreatesNewMutableInstances() throws Exception {
        Appointment in = appointment();

        Appointment out = mapper.copy(in);

        assertNotSame(in.getModified(), out.getModified());
        assertEquals(in.getModified(), out.getModified());
        assertNotSame(in.getXmlDay(), out.getXmlDay());
        assertEquals(in.getXmlDay(), out.getXmlDay());
    }

    @Test
    public void nullValuesStayNull() {
        AppointmentDto dto = mapper.toDto(new Appointment());

        assertNotNull(dto);
        assertNull(dto.getCreated());
        assertNull(dto.getModified());
        assertNull(dto.getXmlDay());
        assertNull(dto.getDay());
        assertNull(dto.getAt());
        assertNull(dto.getPeriod());

        Appointment out = mapper.toEntity(new AppointmentDto());
        assertNotNull(out);
        assertNull(out.getStart());
        assertNull(out.getXmlDay());
        assertNull(out.getInstant());
    }

    private static Appointment appointment() throws Exception {
        Appointment a = new Appointment();
        a.setCreated(new Date(1796634930000L));
        a.setStart(LocalDateTime.of(2026, 12, 7, 10, 15, 30));
        GregorianCalendar modified = new GregorianCalendar(TimeZone.getTimeZone("Asia/Tokyo"));
        modified.setTimeInMillis(1796634930000L);
        a.setModified(modified);
        a.setXmlDay(DatatypeFactory.newInstance().newXMLGregorianCalendar("2026-12-07"));
        a.setDay("2026-12-24");
        Timestamp stamp = new Timestamp(1796634930000L);
        stamp.setNanos(123456789);
        a.setStamp(stamp);
        a.setAt(LocalTime.of(10, 15, 30));
        a.setInstant(Instant.parse("2026-12-07T09:15:30Z"));
        a.setPeriod(YearMonth.of(2026, 12));
        return a;
    }
}
