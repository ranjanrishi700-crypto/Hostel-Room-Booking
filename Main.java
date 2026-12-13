import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.Set;

public class Main {
    private static final Scanner sc = new Scanner(System.in);
    private static final HotelDAO dao = new HotelDAO();
    private static final Set<String> ROOM_TYPES = Set.of("SINGLE", "DOUBLE", "DELUXE", "SUITE");

    public static void main(String[] args) {
        System.out.println("=====================================");
        System.out.println("   HOTEL ROOM BOOKING SYSTEM");
        System.out.println("=====================================");

        String problem;
        try {
            problem = DBConnection.testConnection();
        } catch (IllegalStateException e) {      // driver jar missing
            System.out.println(e.getMessage());
            return;
        }
        if (problem != null) {
            System.out.println("Cannot connect to the database:\n  " + problem);
            return;
        }
        System.out.println("Connected to database.");

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter choice: ");
            try {
                switch (choice) {
                    case 1 -> viewAllRooms();
                    case 2 -> searchAvailable();
                    case 3 -> bookRoom();
                    case 4 -> cancelOrCheckout("CANCELLED");
                    case 5 -> cancelOrCheckout("COMPLETED");
                    case 6 -> viewBookings(false);
                    case 7 -> viewBookings(true);
                    case 8 -> addRoom();
                    case 0 -> { running = false; System.out.println("Goodbye!"); }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            } catch (NoSuchElementException e) {   // input stream closed (Ctrl+D / Ctrl+Z)
                System.out.println("\nInput closed. Goodbye!");
                running = false;
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n--- MAIN MENU ---");
        System.out.println("1. View all rooms");
        System.out.println("2. Search available rooms (by dates)");
        System.out.println("3. Book a room");
        System.out.println("4. Cancel a booking");
        System.out.println("5. Check-out (complete a booking)");
        System.out.println("6. View all bookings");
        System.out.println("7. View my bookings (by phone)");
        System.out.println("8. Add a new room (admin)");
        System.out.println("0. Exit");
    }

    // ---------- actions ----------

    private static void viewAllRooms() throws SQLException {
        printRooms(dao.getAllRooms());
    }

    private static void searchAvailable() throws SQLException {
        LocalDate in  = readDate("Check-in date  (YYYY-MM-DD): ");
        LocalDate out = readDate("Check-out date (YYYY-MM-DD): ");
        if (!validDates(in, out)) return;
        String type = selectRoomType();
        printRooms(dao.getAvailableRooms(in, out, type));
    }

    private static void bookRoom() throws SQLException {
        LocalDate in  = readDate("Check-in date  (YYYY-MM-DD): ");
        LocalDate out = readDate("Check-out date (YYYY-MM-DD): ");
        if (!validDates(in, out)) return;

        String type = selectRoomType();
        List<Room> available = dao.getAvailableRooms(in, out, type);
        if (available.isEmpty()) {
            System.out.println("Sorry, no rooms are available for those dates.");
            return;
        }
        printRooms(available);

        int roomId = readInt("Enter Room ID to book: ");
        if (available.stream().noneMatch(r -> r.getId() == roomId)) {
            System.out.println("That Room ID is not in the available list.");
            return;
        }
        String name  = readNonEmpty("Customer name: ");
        String phone = readPhone("Phone (10 digits): ");
        System.out.print("Email (optional): ");
        String email = sc.nextLine().trim();

        int bookingId = dao.bookRoom(name, phone, email.isEmpty() ? null : email, roomId, in, out);
        if (bookingId == -1) {
            System.out.println("Booking failed: room doesn't exist or is already booked for those dates.");
        } else {
            System.out.println("Booking confirmed! Your Booking ID is " + bookingId);
        }
    }

    private static void cancelOrCheckout(String newStatus) throws SQLException {
        int id = readInt("Enter Booking ID: ");
        if (dao.updateBookingStatus(id, newStatus))
            System.out.println("Booking " + id + " marked as " + newStatus + ".");
        else
            System.out.println("No active (CONFIRMED) booking found with that ID.");
    }

    private static void viewBookings(boolean byPhone) throws SQLException {
        String phone = byPhone ? readPhone("Enter phone number: ") : null;
        List<Booking> list = dao.getBookings(phone);
        if (list.isEmpty()) { System.out.println("No bookings found."); return; }
        System.out.printf("%-4s %-18s %-12s %-6s %-24s %-12s %s%n",
                "ID", "Customer", "Phone", "Room", "Stay", "Amount", "Status");
        System.out.println("-".repeat(95));
        list.forEach(System.out::println);
    }

    private static void addRoom() throws SQLException {
        String number = readNonEmpty("Room number: ");
        String type;
        while (!ROOM_TYPES.contains(type = readNonEmpty("Type (SINGLE/DOUBLE/DELUXE/SUITE): ").toUpperCase()))
            System.out.println("Type must be SINGLE, DOUBLE, DELUXE or SUITE.");
        double price = readDouble("Price per night: ");
        try {
            dao.addRoom(number, type, price);
            System.out.println("Room added.");
        } catch (java.sql.SQLIntegrityConstraintViolationException e) {
            System.out.println("A room with that number already exists.");
        }
    }

    // ---------- helpers ----------

    // Returns null when the user selects ALL room types.
    private static String selectRoomType() {
        System.out.println("\n--- SELECT ROOM TYPE ---");
        System.out.println("0. ALL available room types");
        System.out.println("1. SINGLE");
        System.out.println("2. DOUBLE");
        System.out.println("3. DELUXE");
        System.out.println("4. SUITE");
        while (true) {
            int choice = readInt("Choose room type (0-4): ");
            switch (choice) {
                case 0: return null;
                case 1: return "SINGLE";
                case 2: return "DOUBLE";
                case 3: return "DELUXE";
                case 4: return "SUITE";
                default: System.out.println("Invalid choice. Please select 0, 1, 2, 3 or 4.");
            }
        }
    }

    private static void printRooms(List<Room> rooms) {
        if (rooms.isEmpty()) { System.out.println("No rooms found."); return; }
        System.out.printf("%-5s %-8s %-9s %s%n", "ID", "Number", "Type", "Price/Night");
        System.out.println("-".repeat(40));
        rooms.forEach(System.out::println);
    }

    private static boolean validDates(LocalDate in, LocalDate out) {
        if (in.isBefore(LocalDate.now())) {
            System.out.println("Check-in date can't be in the past.");
            return false;
        }
        if (!out.isAfter(in)) {
            System.out.println("Check-out must be after check-in.");
            return false;
        }
        return true;
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try { return Integer.parseInt(sc.nextLine().trim()); }
            catch (NumberFormatException e) { System.out.println("Please enter a valid number."); }
        }
    }

    private static double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                double d = Double.parseDouble(sc.nextLine().trim());
                if (d > 0) return d;
                System.out.println("Must be greater than 0.");
            } catch (NumberFormatException e) { System.out.println("Please enter a valid amount."); }
        }
    }

    private static LocalDate readDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            try { return LocalDate.parse(sc.nextLine().trim()); }
            catch (DateTimeParseException e) { System.out.println("Use format YYYY-MM-DD."); }
        }
    }

    private static String readNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("This field can't be empty.");
        }
    }

    private static String readPhone(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            if (s.matches("\\d{10}")) return s;
            System.out.println("Phone must be exactly 10 digits.");
        }
    }
}
