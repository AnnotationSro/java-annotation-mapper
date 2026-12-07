package sk.annotation.library.jam.example.ex28;

import org.junit.jupiter.api.Test;
import sk.annotation.library.jam.utils.MapperUtil;

import java.sql.Date;
import java.sql.Time;
import java.time.*;
import java.time.format.DateTimeParseException;

import static org.junit.jupiter.api.Assertions.*;

public class DateTimeTextMapperTest {
    private static final ZoneId ZONE = ZoneId.systemDefault();

    private final DateTimeTextMapper mapper = MapperUtil.getMapper(DateTimeTextMapper.class);

    @Test
    public void textIsParsedAsTheTypeItDescribes() {
        TextValues text = new TextValues();
        // Offset also without colon
        text.setZoned("2026-12-07T10:15:30+0200");
        text.setOffsetTime("10:15:30+02:00");
        text.setYear("2026");
        text.setYearMonth("2026-12");
        // Date-time text projected to its date in the system zone
        text.setLocalDate("2026-12-07T10:15:30");
        text.setSqlDate("2026-12-07");
        text.setSqlTime("10:15:30");
        text.setXmlTime("10:15:30");
        text.setLocalDateTime("2026-12-07");

        TypedValues values = mapper.parse(text);

        assertEquals(OffsetDateTime.of(2026, 12, 7, 10, 15, 30, 0, ZoneOffset.ofHours(2)).toInstant(), values.getZoned().toInstant());
        assertEquals(ZONE, values.getZoned().getZone());
        assertEquals(LocalTime.of(10, 15, 30), values.getOffsetTime().withOffsetSameInstant(ZoneOffset.ofHours(2)).toLocalTime());
        assertEquals(Year.of(2026), values.getYear());
        assertEquals(YearMonth.of(2026, 12), values.getYearMonth());
        assertEquals(LocalDate.of(2026, 12, 7), values.getLocalDate());
        assertEquals(Date.valueOf("2026-12-07"), values.getSqlDate());
        assertEquals(Time.valueOf("10:15:30"), values.getSqlTime());
        // Time keeps the XML Schema type xs:time
        assertEquals("10:15:30", values.getXmlTime().toXMLFormat());
        // Date is anchored at the start of the day
        assertEquals(LocalDateTime.of(2026, 12, 7, 0, 0), values.getLocalDateTime());
    }

    @Test
    public void valuesAreFormattedAsIsoText() {
        TypedValues values = new TypedValues();
        values.setYear(Year.of(2026));
        values.setYearMonth(YearMonth.of(2026, 12));
        values.setLocalDate(LocalDate.of(2026, 12, 7));
        values.setSqlDate(Date.valueOf("2026-12-07"));
        values.setSqlTime(Time.valueOf("10:15:30"));
        values.setLocalDateTime(LocalDateTime.of(2026, 12, 7, 10, 15, 30));

        TextValues text = mapper.format(values);

        assertEquals("2026", text.getYear());
        assertEquals("2026-12", text.getYearMonth());
        assertEquals("2026-12-07", text.getLocalDate());
        assertEquals("2026-12-07", text.getSqlDate());
        assertEquals("10:15:30", text.getSqlTime());
        assertEquals("2026-12-07T10:15:30", text.getLocalDateTime());
        assertNull(text.getZoned());
        assertNull(text.getXmlTime());
    }

    @Test
    public void textRoundTrip() {
        TypedValues values = new TypedValues();
        values.setZoned(ZonedDateTime.of(2026, 12, 7, 10, 15, 30, 0, ZONE));
        values.setOffsetTime(OffsetTime.of(10, 15, 30, 0, ZoneOffset.ofHours(2)));

        TypedValues back = mapper.parse(mapper.format(values));

        assertEquals(values.getZoned(), back.getZoned());
        assertEquals(values.getOffsetTime().toLocalTime(), back.getOffsetTime().withOffsetSameInstant(ZoneOffset.ofHours(2)).toLocalTime());
    }

    @Test
    public void blankTextIsNullAndInvalidTextThrows() {
        TextValues blank = new TextValues();
        blank.setYear("  ");
        assertNull(mapper.parse(blank).getYear());

        TextValues invalid = new TextValues();
        // A plain number is not an ISO year
        invalid.setYear("42");
        assertThrows(DateTimeParseException.class, () -> mapper.parse(invalid));
    }
}
