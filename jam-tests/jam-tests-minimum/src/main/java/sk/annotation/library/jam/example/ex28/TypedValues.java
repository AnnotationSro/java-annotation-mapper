package sk.annotation.library.jam.example.ex28;

import javax.xml.datatype.XMLGregorianCalendar;
import java.sql.Date;
import java.sql.Time;
import java.time.*;

// Values parsed from TextValues
public class TypedValues {
    private ZonedDateTime zoned;
    private OffsetTime offsetTime;
    private Year year;
    private YearMonth yearMonth;
    private LocalDate localDate;
    private Date sqlDate;
    private Time sqlTime;
    private XMLGregorianCalendar xmlTime;
    private LocalDateTime localDateTime;

    public ZonedDateTime getZoned() {
        return zoned;
    }

    public void setZoned(ZonedDateTime zoned) {
        this.zoned = zoned;
    }

    public OffsetTime getOffsetTime() {
        return offsetTime;
    }

    public void setOffsetTime(OffsetTime offsetTime) {
        this.offsetTime = offsetTime;
    }

    public Year getYear() {
        return year;
    }

    public void setYear(Year year) {
        this.year = year;
    }

    public YearMonth getYearMonth() {
        return yearMonth;
    }

    public void setYearMonth(YearMonth yearMonth) {
        this.yearMonth = yearMonth;
    }

    public LocalDate getLocalDate() {
        return localDate;
    }

    public void setLocalDate(LocalDate localDate) {
        this.localDate = localDate;
    }

    public Date getSqlDate() {
        return sqlDate;
    }

    public void setSqlDate(Date sqlDate) {
        this.sqlDate = sqlDate;
    }

    public Time getSqlTime() {
        return sqlTime;
    }

    public void setSqlTime(Time sqlTime) {
        this.sqlTime = sqlTime;
    }

    public XMLGregorianCalendar getXmlTime() {
        return xmlTime;
    }

    public void setXmlTime(XMLGregorianCalendar xmlTime) {
        this.xmlTime = xmlTime;
    }

    public LocalDateTime getLocalDateTime() {
        return localDateTime;
    }

    public void setLocalDateTime(LocalDateTime localDateTime) {
        this.localDateTime = localDateTime;
    }
}
