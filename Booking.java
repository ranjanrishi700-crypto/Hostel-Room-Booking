import java.time.LocalDate;

public class Booking {
    private int id;
    private String customerName;
    private String phone;
    private String roomNumber;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private double total;
    private String status;

    public Booking(int id, String customerName, String phone, String roomNumber,
                   LocalDate checkIn, LocalDate checkOut, double total, String status) {
        this.id = id; this.customerName = customerName; this.phone = phone;
        this.roomNumber = roomNumber; this.checkIn = checkIn; this.checkOut = checkOut;
        this.total = total; this.status = status;
    }

    @Override
    public String toString() {
        return String.format("%-4d %-18s %-12s %-6s %s -> %s  Rs.%-9.2f %s",
                id, customerName, phone, roomNumber, checkIn, checkOut, total, status);
    }
}
