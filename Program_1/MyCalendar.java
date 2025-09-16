import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Calendar: holds events and supports load/save/add/delete/list/view operations.
 */
public class MyCalendar {
    private final List<Event> events = new ArrayList<>();

    /**
     * Load events from an events.txt file with the format described in the assignment.
     * Each event occupies two lines: name, then descriptor.
     */
    public void loadFromFile(Path path) throws IOException {
        if (!Files.exists(path)) {
            throw new FileNotFoundException("Error: events.txt not found.");
        }
        List<String> lines = Files.readAllLines(path);
        events.clear();
        for (int i = 0; i < lines.size();) {
            String name = lines.get(i).trim();
            i++;
            // skip empty lines
            if (name.isEmpty()) continue;
            if (i >= lines.size()) break;
            String spec = lines.get(i).trim();
            i++;
            try {
                Event e = parseSpec(name, spec);
                events.add(e);
            } catch (Exception ex) {
                System.err.println("Warning: skipped invalid event spec for '" + name + "'. Reason: " + ex.getMessage());
            }
        }
    }

    /**
     * Save current events into output.txt (simple format similar to input).
     */
    public void saveToFile(Path out) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Event e : events) {
            lines.add(e.getName());
            if (e.isOneTime()) {
                DateTimeFormatter df = DateTimeFormatter.ofPattern("M/d/yyyy");
                lines.add(String.format("%s %s %s", df.format(e.getOneTimeDate()),
                        e.getStartTime().toString(), e.getEndTime().toString()));
            } else {
                // recurring
                StringBuilder days = new StringBuilder();
                DayOfWeek[] order = {DayOfWeek.SUNDAY,DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.WEDNESDAY,DayOfWeek.THURSDAY,DayOfWeek.FRIDAY,DayOfWeek.SATURDAY};
                for (DayOfWeek d : order) {
                    if (e.getRecurringDays().contains(d)) days.append(shortDayLetter(d));
                }
                DateTimeFormatter df = DateTimeFormatter.ofPattern("M/d/yyyy");
                lines.add(String.format("%s %s %s %s %s", days.toString(), e.getStartTime().toString(), e.getEndTime().toString(), df.format(e.getRecurringStart()), df.format(e.getRecurringEnd())));
            }
        }
        Files.write(out, lines);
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

    /**
     * Parse a second-line spec for an event into an Event object.
     * Recognizes either:
     *   recurring: letters (SMTWRFA) startTime endTime M/D/YYYY M/D/YYYY
     *   one-time: M/D/YYYY startTime endTime
     */
    private Event parseSpec(String name, String spec) {
        String[] tokens = spec.trim().split("\\s+");
        // If first token matches date pattern mm/dd/yyyy -> one-time
        if (tokens.length >= 3 && tokens[0].matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
            LocalDate date = parseDate(tokens[0]);
            LocalTime s = LocalTime.parse(tokens[1]);
            LocalTime e = LocalTime.parse(tokens[2]);
            return new Event(name, date, s, e);
        } else {
            // recurring
            if (tokens.length < 5) throw new IllegalArgumentException("Invalid recurring format");
            String days = tokens[0].toUpperCase();
            LocalTime s = LocalTime.parse(tokens[1]);
            LocalTime e = LocalTime.parse(tokens[2]);
            LocalDate from = parseDate(tokens[3]);
            LocalDate to = parseDate(tokens[4]);
            Set<DayOfWeek> dowSet = new HashSet<>();
            for (char c : days.toCharArray()) {
                switch (c) {
                    case 'S': dowSet.add(DayOfWeek.SUNDAY); break;
                    case 'M': dowSet.add(DayOfWeek.MONDAY); break;
                    case 'T': dowSet.add(DayOfWeek.TUESDAY); break;
                    case 'W': dowSet.add(DayOfWeek.WEDNESDAY); break;
                    case 'R': dowSet.add(DayOfWeek.THURSDAY); break;
                    case 'F': dowSet.add(DayOfWeek.FRIDAY); break;
                    case 'A': dowSet.add(DayOfWeek.SATURDAY); break;
                    default: // ignore
                }
            }
            return new Event(name, dowSet, s, e, from, to);
        }
    }

    private LocalDate parseDate(String s) {
        String[] p = s.split("/");
        int m = Integer.parseInt(p[0]);
        int d = Integer.parseInt(p[1]);
        int y = Integer.parseInt(p[2]);
        return LocalDate.of(y, m, d);
    }

    public List<Event> getEvents() {
        return events;
    }

    public void addEvent(Event e) {
        events.add(e);
    }

    public boolean hasConflict(Event candidate) {
        for (Event e : events) {
            if (candidate.conflictsWith(e)) return true;
        }
        return false;
    }

    /**
     * Return list of events occurring on date sorted by start time.
     */
    public List<Event> eventsOn(LocalDate date) {
        return events.stream()
                .filter(ev -> ev.occursOn(date))
                .sorted(Comparator.comparing(Event::getStartTime))
                .collect(Collectors.toList());
    }

    /**
     * Delete a selected one-time event by date and name. Returns true if deleted.
     */
    public boolean deleteSelectedOneTime(LocalDate date, String name) {
        Iterator<Event> it = events.iterator();
        while (it.hasNext()) {
            Event e = it.next();
            if (e.isOneTime() && e.getOneTimeDate().equals(date) && e.getName().equalsIgnoreCase(name)) {
                it.remove();
                return true;
            }
        }
        return false;
    }

    /**
     * Delete all one-time events on a date.
     */
    public int deleteAllOneTimeOn(LocalDate date) {
        int before = events.size();
        events.removeIf(e -> e.isOneTime() && e.getOneTimeDate().equals(date));
        return before - events.size();
    }

    /**
     * Delete recurring event by name.
     */
    public boolean deleteRecurringByName(String name) {
        Iterator<Event> it = events.iterator();
        boolean removed = false;
        while (it.hasNext()) {
            Event e = it.next();
            if (!e.isOneTime() && e.getName().equalsIgnoreCase(name)) {
                it.remove();
                removed = true;
            }
        }
        return removed;
    }

    /**
     * Returns string grouping one-time events by year and recurring events separately.
     */
    public String eventListString() {
        StringBuilder sb = new StringBuilder();
        sb.append("ONE TIME EVENTS\n\n");
        Map<Integer, List<Event>> byYear = events.stream()
                .filter(Event::isOneTime)
                .sorted(Comparator.comparing(Event::getOneTimeDate).thenComparing(Event::getStartTime))
                .collect(Collectors.groupingBy(e -> e.getOneTimeDate().getYear(), LinkedHashMap::new, Collectors.toList()));
        for (Integer y : byYear.keySet()) {
            sb.append(y).append("\n");
            for (Event e : byYear.get(y)) {
                DateTimeFormatter df = DateTimeFormatter.ofPattern("EEEE MMMM d");
                sb.append("  ").append(df.format(e.getOneTimeDate()))
                        .append(" ").append(e.getStartTime()).append(" - ").append(e.getEndTime())
                        .append(" ").append(e.getName()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("\nRECURRING EVENTS\n");
        List<Event> rec = events.stream().filter(e -> !e.isOneTime())
                .sorted(Comparator.comparing(Event::getRecurringStart))
                .collect(Collectors.toList());
        for (Event e : rec) {
            sb.append(e.getName()).append("\n");
            // produce line similar to sample
            StringBuilder days = new StringBuilder();
            DayOfWeek[] order = {DayOfWeek.SUNDAY,DayOfWeek.MONDAY,DayOfWeek.TUESDAY,DayOfWeek.WEDNESDAY,DayOfWeek.THURSDAY,DayOfWeek.FRIDAY,DayOfWeek.SATURDAY};
            for (DayOfWeek d : order) {
                if (e.getRecurringDays().contains(d)) days.append(shortDayLetter(d));
            }
            DateTimeFormatter df = DateTimeFormatter.ofPattern("M/d/yyyy");
            sb.append(String.format("%s %s %s %s %s\n",
                    days.toString(), e.getStartTime().toString(), e.getEndTime().toString(), df.format(e.getRecurringStart()), df.format(e.getRecurringEnd())));
        }
        return sb.toString();
    }
}
