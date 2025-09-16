import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

// Run: javac *.java <- converts to class and builds application
// java MyCalendarTester


/**
 * MyCalendarTester: Console-based driver for the calendar application.
 * 
 * Responsibilities:
 * - Loads existing events from "events.txt".
 * - Shows an initial month calendar with today highlighted.
 * - Provides main menu: view day/month, create event, go to date, list events, delete, quit.
 * - Delegates event management to MyCalendar class.
 */

public class MyCalendarTester {
    // Shared scanner for user input
    private static final Scanner SC = new Scanner(System.in);

    // Date formatters
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("E, MMM d yyyy");
    private static final DateTimeFormatter MONTH_HEADER = DateTimeFormatter.ofPattern("MMMM yyyy");

    public static void main(String[] args) {
        MyCalendar cal = new MyCalendar();
        Path eventsPath = Paths.get("events.txt");

        // Load existing events from file
        try {
            cal.loadFromFile(eventsPath);
            System.out.println("Loading is done!");
        } catch (Exception ex) {
            System.out.println("Error: events.txt not found. Starting with empty calendar.");
        }

        // Show initial month calendar (today highlighted, events ignored)
        printInitialMonth(LocalDate.now().withDayOfMonth(1));

        // Main menu loop
        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("Select one of the following main menu options:");
            System.out.println("[V]iew by  [C]reate  [G]o to  [E]vent list  [D]elete  [Q]uit");

            String cmd = SC.nextLine().trim();
            if (cmd.isEmpty()) {
                System.out.println("Invalid option. Please choose from the menu.");
                continue;
            }

            char c = Character.toUpperCase(cmd.charAt(0));
            switch (c) {
                case 'V': handleView(cal); break;
                case 'C': handleCreate(cal); break;
                case 'G': handleGoTo(cal); break;
                case 'E': System.out.println(cal.eventListString()); break;
                case 'D': handleDelete(cal); break;
                case 'Q':
                    // Save events before quitting
                    try {
                        cal.saveToFile(Paths.get("output.txt"));
                        System.out.println("Good Bye");
                    } catch (Exception ex) {
                        System.err.println("Could not save to output.txt: " + ex.getMessage());
                    }
                    running = false;
                    break;
                default:
                    System.out.println("Invalid option. Please choose from the menu.");
            }
        }
    }

    // ------------------------
    // INITIAL CALENDAR DISPLAY
    // ------------------------

    /**
     * Prints the current month on startup.
     * Only today is highlighted using brackets.
     * Events are ignored in this view.
     */
    private static void printInitialMonth(LocalDate firstOfMonth) {
        YearMonth ym = YearMonth.from(firstOfMonth);
        System.out.println(" " + MONTH_HEADER.format(firstOfMonth));
        System.out.println("Su Mo Tu We Th Fr Sa");

        LocalDate cursor = firstOfMonth.withDayOfMonth(1);
        int firstDow = cursor.getDayOfWeek().getValue() % 7; // Sunday=0

        // Leading spaces
        for (int i = 0; i < firstDow; i++) System.out.print("   ");

        int days = ym.lengthOfMonth();
        for (int d = 1; d <= days; d++) {
            LocalDate day = cursor.withDayOfMonth(d);
            boolean todayFlag = day.equals(LocalDate.now());

            String out = todayFlag ? String.format("[%2d]", d) : String.format(" %2d ", d);
            System.out.print(out);

            // New line after Saturday
            if (day.getDayOfWeek() == DayOfWeek.SATURDAY) System.out.println();
        }
        System.out.println();
    }

    // ------------------------
    // MENU HANDLERS
    // ------------------------

    /** Handles the [V]iew menu option. User chooses day or month view. */
    private static void handleView(MyCalendar cal) {
        System.out.println("[D]ay view or [M]onth view ?");
        String choice = SC.nextLine().trim();
        if (choice.isEmpty()) return;
        char ch = Character.toUpperCase(choice.charAt(0));

        if (ch == 'D') dayViewLoop(cal, LocalDate.now());
        else if (ch == 'M') monthViewLoop(cal, LocalDate.now().withDayOfMonth(1));
        else System.out.println("Invalid option.");
    }

    /** Loop for day view navigation: previous/next/back. */
    private static void dayViewLoop(MyCalendar cal, LocalDate date) {
        boolean back = false;
        LocalDate cur = date;

        while (!back) {
            System.out.println(DAY_FORMATTER.format(cur));

            List<Event> evs = cal.eventsOn(cur);
            if (evs.isEmpty()) System.out.println("  (no events)");
            else for (Event e : evs)
                System.out.printf("%s : %s - %s\n", e.getName(), e.getStartTime(), e.getEndTime());

            System.out.println("\n[P]revious  [N]ext  [G]o back to menu ?");
            String in = SC.nextLine().trim();
            if (in.isEmpty()) continue;

            char ch = Character.toUpperCase(in.charAt(0));
            if (ch == 'P') cur = cur.minusDays(1);
            else if (ch == 'N') cur = cur.plusDays(1);
            else if (ch == 'G') back = true;
            else System.out.println("Invalid option.");
        }
    }

    /** Loop for month view navigation: previous/next/back. */
    private static void monthViewLoop(MyCalendar cal, LocalDate firstOfMonth) {
        boolean back = false;
        LocalDate cur = firstOfMonth.withDayOfMonth(1);

        while (!back) {
            printMonth(cal, cur);

            System.out.println("\n[P]revious  [N]ext  [G]o back to menu ?");
            String in = SC.nextLine().trim();
            if (in.isEmpty()) continue;

            char ch = Character.toUpperCase(in.charAt(0));
            if (ch == 'P') cur = cur.minusMonths(1).withDayOfMonth(1);
            else if (ch == 'N') cur = cur.plusMonths(1).withDayOfMonth(1);
            else if (ch == 'G') back = true;
            else System.out.println("Invalid option.");
        }
    }

    /** Prints a month with today and event days highlighted. */
    private static void printMonth(MyCalendar cal, LocalDate firstOfMonth) {
        YearMonth ym = YearMonth.from(firstOfMonth);
        System.out.println(" " + MONTH_HEADER.format(firstOfMonth));
        System.out.println("Su Mo Tu We Th Fr Sa");

        LocalDate cursor = firstOfMonth.withDayOfMonth(1);
        int firstDow = cursor.getDayOfWeek().getValue() % 7;

        for (int i = 0; i < firstDow; i++) System.out.print("   ");

        int days = ym.lengthOfMonth();
        for (int d = 1; d <= days; d++) {
            LocalDate day = cursor.withDayOfMonth(d);
            boolean today = day.equals(LocalDate.now());
            boolean hasEvent = !cal.eventsOn(day).isEmpty();

            String out;
            if (today) out = String.format("[%2d]", d);
            else if (hasEvent) out = String.format("{%2d}", d);
            else out = String.format(" %2d ", d);

            System.out.print(out);
            if (day.getDayOfWeek() == DayOfWeek.SATURDAY) System.out.println();
        }
        System.out.println();
    }

    /** Handles creation of a new event by prompting user input. */
    private static void handleCreate(MyCalendar cal) {
        try {
            System.out.println("Name:");
            String name = SC.nextLine().trim();

            System.out.println("Date: MM/DD/YYYY");
            String dateStr = SC.nextLine().trim();
            if (!dateStr.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
                System.out.println("Invalid date format. Please use MM/DD/YYYY.");
                return;
            }

            String[] p = dateStr.split("/");
            LocalDate date = LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[0]), Integer.parseInt(p[1]));

            System.out.println("Starting time (HH:MM 24-hour):");
            LocalTime s = LocalTime.parse(SC.nextLine().trim());

            System.out.println("Ending time (HH:MM 24-hour):");
            LocalTime e = LocalTime.parse(SC.nextLine().trim());

            Event candidate = new Event(name, date, s, e);

            if (cal.hasConflict(candidate)) {
                System.out.println("Time conflict. Cannot create event.");
                return;
            }

            cal.addEvent(candidate);
            System.out.println("Event created.");
        } catch (Exception ex) {
            System.out.println("Invalid input. Please try again.");
        }
    }

    /** Handles "Go to" option: displays events on a specific date. */
    private static void handleGoTo(MyCalendar cal) {
        System.out.println("Enter date (MM/DD/YYYY):");
        String dateStr = SC.nextLine().trim();
        if (!dateStr.matches("\\d{1,2}/\\d{1,2}/\\d{4}")) {
            System.out.println("Invalid date format.");
            return;
        }

        String[] p = dateStr.split("/");
        LocalDate date = LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[0]), Integer.parseInt(p[1]));

        System.out.println(DAY_FORMATTER.format(date));
        List<Event> evs = cal.eventsOn(date);
        if (evs.isEmpty()) System.out.println("  (no events)");
        else for (Event e : evs)
            System.out.printf("%s : %s - %s\n", e.getName(), e.getStartTime(), e.getEndTime());
    }

    /** Handles deleting events: one, all on a date, or recurring. */
    private static void handleDelete(MyCalendar cal) {
        System.out.println("[S]elected  [A]ll  [R]ecurring ?");
        String choice = SC.nextLine().trim();
        if (choice.isEmpty()) return;
        char ch = Character.toUpperCase(choice.charAt(0));

        if (ch == 'S') {
            System.out.println("Enter the date [MM/DD/YYYY]");
            String d = SC.nextLine().trim();
            try {
                String[] p = d.split("/");
                LocalDate date = LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[0]), Integer.parseInt(p[1]));
                List<Event> evs = cal.eventsOn(date);
                if (evs.isEmpty()) {
                    System.out.println("No events on this date.");
                    return;
                }

                System.out.println("Events on " + date + ":");
                for (Event e : evs) System.out.printf("  %s %s-%s\n", e.getName(), e.getStartTime(), e.getEndTime());

                System.out.println("Enter the name of the event to delete:");
                String name = SC.nextLine().trim();
                boolean ok = cal.deleteSelectedOneTime(date, name);
                System.out.println(ok ? "Deleted." : "Error: event not found.");
            } catch (Exception ex) {
                System.out.println("Invalid date format.");
            }
        } else if (ch == 'A') {
            System.out.println("Enter the date [MM/DD/YYYY]");
            String d = SC.nextLine().trim();
            try {
                String[] p = d.split("/");
                LocalDate date = LocalDate.of(Integer.parseInt(p[2]), Integer.parseInt(p[0]), Integer.parseInt(p[1]));
                int removed = cal.deleteAllOneTimeOn(date);
                System.out.println("Removed " + removed + " events.");
            } catch (Exception ex) {
                System.out.println("Invalid date format.");
            }
        } else if (ch == 'R') {
            System.out.println("Enter the name of recurring event to delete:");
            String name = SC.nextLine().trim();
            boolean ok = cal.deleteRecurringByName(name);
            System.out.println(ok ? "Recurring event deleted." : "Error: No such recurring event found.");
        } else {
            System.out.println("Invalid option.");
        }
    }
}
