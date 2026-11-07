package ro.catalog;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

// A clock the tests can move: clock.setDate(2027-06-15) and the whole app believes it is that day
public class MutableClock extends Clock {

    private final ZoneId zone;
    private Instant instant;

    public MutableClock(LocalDate date) {
        this.zone = ZoneId.systemDefault();
        setDate(date);
    }

    public void setDate(LocalDate date) {
        this.instant = date.atStartOfDay(zone).toInstant();
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.fixed(instant, zone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
}
