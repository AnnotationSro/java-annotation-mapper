package sk.annotation.library.jam.example.ex28;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Date;

// Values are converted in the system default zone
public class AppointmentDto {
    private LocalDateTime created;
    private Date start;
    private ZonedDateTime modified;
    private LocalDate xmlDay;
    private LocalDate day;
    private Instant stamp;
    private String at;
    private String instant;
    private String period;

    public LocalDateTime getCreated() {
        return created;
    }

    public void setCreated(LocalDateTime created) {
        this.created = created;
    }

    public Date getStart() {
        return start;
    }

    public void setStart(Date start) {
        this.start = start;
    }

    public ZonedDateTime getModified() {
        return modified;
    }

    public void setModified(ZonedDateTime modified) {
        this.modified = modified;
    }

    public LocalDate getXmlDay() {
        return xmlDay;
    }

    public void setXmlDay(LocalDate xmlDay) {
        this.xmlDay = xmlDay;
    }

    public LocalDate getDay() {
        return day;
    }

    public void setDay(LocalDate day) {
        this.day = day;
    }

    public Instant getStamp() {
        return stamp;
    }

    public void setStamp(Instant stamp) {
        this.stamp = stamp;
    }

    public String getAt() {
        return at;
    }

    public void setAt(String at) {
        this.at = at;
    }

    public String getInstant() {
        return instant;
    }

    public void setInstant(String instant) {
        this.instant = instant;
    }

    public String getPeriod() {
        return period;
    }

    public void setPeriod(String period) {
        this.period = period;
    }
}
