import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Represents either a one-time event or a recurring event.
 *
 * One-time: has a LocalDate and start/end LocalTime.
 * Recurring: has a Set<DayOfWeek>, start/end LocalTime, startDate and endDate bounds.
 */
public class Event {
    private final String name;

    // If oneTime == true: use oneTimeDate + startTime/endTime
    private final boolean oneTime;
    // one-time fields
    private final LocalDate oneTimeDate;
    private final LocalTime startTime;
    private final LocalTime endTime;

    // recurring fields (if oneTime == false)
    private final Set<DayOfWeek> recurringDays; // e.g., MONDAY, WEDNESDAY
    private final LocalDate recurringStart; // first date inclusive
    private final LocalDate recurringEnd;   // last date inclusive

    // Constructor for one-time event
    public Event(String name, LocalDate date, LocalTime start, LocalTime end) {
        this.name = name;
        this.oneTime = true;
        this.oneTimeDate = date;
        this.startTime = start;
        this.endTime = end;
        this.recurringDays = null;
        this.recurringStart = null;
        this.recurringEnd = null;
    }

    // Constructor for recurring event
    public Event(String name, Set<DayOfWeek> days, LocalTime start, LocalTime end, LocalDate from, LocalDate to) {
        this.name = name;
        this.oneTime = false;
        this.oneTimeDate = null;
        this.startTime = start;
        this.endTime = end;
        this.recurringDays = new HashSet<>(days);
        this.recurringStart = from;
        this.recurringEnd = to;
    }

    public String getName() { return name; }
    public boolean isOneTime() { return oneTime; }
    public LocalDate getOneTimeDate() { return oneTimeDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public Set<DayOfWeek> getRecurringDays() { return recurringDays; }
    public LocalDate getRecurringStart() { return recurringStart; }
    public LocalDate getRecurringEnd() { return recurringEnd; }

    /**
     * Returns true if this event occurs on the given date.
     */
    public boolean occursOn(LocalDate date) {
        if (oneTime) {
            return oneTimeDate.equals(date);
        } else {
            if (date.isBefore(recurringStart) || date.isAfter(recurringEnd)) return false;
            DayOfWeek dow = date.getDayOfWeek();
            return recurringDays.contains(dow);
        }
    }

    /**
     * Check whether this event conflicts in time with another event.
     * For recurring vs recurring we check whether there exists at least one overlapping date
     * in the intersection of their ranges that falls on a shared weekday and whose times overlap.
     */
    public boolean conflictsWith(Event other) {
        // one-time vs one-time
        if (this.oneTime && other.oneTime) {
            if (!this.oneTimeDate.equals(other.oneTimeDate)) return false;
            return timesOverlap(this.startTime, this.endTime, other.startTime, other.endTime);
        }

        // one-time vs recurring
        if (this.oneTime && !other.oneTime) {
            if (!other.occursOn(this.oneTimeDate)) return false;
            return timesOverlap(this.startTime, this.endTime, other.startTime, other.endTime);
        }
        if (!this.oneTime && other.oneTime) {
            return other.conflictsWith(this);
        }

        // recurring vs recurring
        // find overlap date range
        LocalDate from = this.recurringStart.isAfter(other.recurringStart) ? this.recurringStart : other.recurringStart;
        LocalDate to = this.recurringEnd.isBefore(other.recurringEnd) ? this.recurringEnd : other.recurringEnd;
        if (from.isAfter(to)) return false;

        // iterate dates from 'from' to 'to' - stop early if we find a match
        LocalDate cur = from;
        while (!cur.isAfter(to)) {
            DayOfWeek dow = cur.getDayOfWeek();
            if (this.recurringDays.contains(dow) && other.recurringDays.contains(dow)) {
                if (timesOverlap(this.startTime, this.endTime, other.startTime, other.endTime)) return true;
            }
            cur = cur.plusDays(1);
        }
        return false;
    }

    private boolean timesOverlap(LocalTime s1, LocalTime e1, LocalTime s2, LocalTime e2) {
        return s1.isBefore(e2) && s2.isBefore(e1);
    }

    /**
     * For printing in Event List.
     */
    public String toOneLineString() {
        DateTimeFormatter timeFmt = DateTimeFormatter.ofPattern("H:mm");
        if (oneTime) {
            DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("EEEE MMM d yyyy");
            return String.format("%s %s - %s %s",
                    dateFmt.format(oneTimeDate),
                    startTime.format(timeFmt),
                    endTime.format(timeFmt),
                    name);
        } else {
            // recurring: print days as letters e.g., MW, TR etc.
            StringBuilder days = new StringBuilder();
            // order: S M T W R F A (SUNDAY=1)
            DayOfWeek[] order = {DayOfWeek.SUNDAY,DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.WEDNESDAY,DayOfWeek.THURSDAY,DayOfWeek.FRIDAY,DayOfWeek.SATURDAY};
            for (DayOfWeek d : order) {
                if (recurringDays.contains(d)) {
                    days.append(shortDayLetter(d));
                }
            }
            DateTimeFormatter df = DateTimeFormatter.ofPattern("M/d/yyyy");
            return String.format("%s\n%s %s %s %s %s",
                    name,
                    days.toString(),
                    startTime.format(timeFmt),
                    endTime.format(timeFmt),
                    df.format(recurringStart),
                    df.format(recurringEnd));
        }
    }

    private String shortDayLetter(DayOfWeek d) {
        switch (d) {
            case SUNDAY: return "S";
            case MONDAY: return "M";
            case TUESDAY: return "T";
            case WEDNESDAY: return "W";
            case THURSDAY: return "R";
            case FRIDAY: return "F";
            case SATURDAY: return "A";
            default: return "?";
        }
    }

    @Override
    public String toString() {
        return toOneLineString();
    }
}
