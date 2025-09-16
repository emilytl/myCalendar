import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Represents a time interval on a specific date (for one-time events).
 */
public class TimeInterval {
    private final LocalDate date;
    private final LocalTime start;
    private final LocalTime end;

    public TimeInterval(LocalDate date, LocalTime start, LocalTime end) {
        if (end.isBefore(start) || end.equals(start)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        this.date = date;
        this.start = start;
        this.end = end;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalTime getStart() {
        return start;
    }

    public LocalTime getEnd() {
        return end;
    }

    /**
     * Checks overlap between two intervals that are on the same date.
     */
    public boolean overlaps(TimeInterval other) {
        if (!this.date.equals(other.date)) return false;
        // overlap if start < other.end && other.start < end
        return this.start.isBefore(other.end) && other.start.isBefore(this.end);
    }

    @Override
    public String toString() {
        return start.toString() + " - " + end.toString();
    }
}
