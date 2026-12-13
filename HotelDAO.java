import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/** All database operations live here (Data Access Object pattern). */
public class HotelDAO {

    // ---------- ROOMS ----------

    public boolean addRoom(String number, String type, double price) throws SQLException {
        if (price <= 0) throw new IllegalArgumentException("Price must be greater than 0");
        String sql = "INSERT INTO rooms (room_number, room_type, price_per_night) VALUES (?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, number);
            ps.setString(2, type);
            ps.setDouble(3, price);
            return ps.executeUpdate() == 1;
        }
    }

    public List<Room> getAllRooms() throws SQLException {
        return queryRooms("SELECT * FROM rooms ORDER BY room_number");
    }

    /** Rooms with no CONFIRMED booking overlapping [checkIn, checkOut). */
    public List<Room> getAvailableRooms(LocalDate checkIn, LocalDate checkOut, String typeOrNull)
            throws SQLException {
        StringBuilder sql = new StringBuilder(
            "SELECT * FROM rooms r WHERE NOT EXISTS (" +
            "  SELECT 1 FROM bookings b WHERE b.room_id = r.room_id AND b.status = 'CONFIRMED' " +
            "  AND b.check_in < ? AND b.check_out > ?)");
        if (typeOrNull != null) sql.append(" AND r.room_type = ?");
        sql.append(" ORDER BY r.room_number");

        List<Room> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            ps.setDate(1, Date.valueOf(checkOut));
            ps.setDate(2, Date.valueOf(checkIn));
            if (typeOrNull != null) ps.setString(3, typeOrNull);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRoom(rs));
            }
        }
        return list;
    }

    private List<Room> queryRooms(String sql) throws SQLException {
        List<Room> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRoom(rs));
        }
        return list;
    }

    private Room mapRoom(ResultSet rs) throws SQLException {
        return new Room(rs.getInt("room_id"), rs.getString("room_number"),
                        rs.getString("room_type"), rs.getDouble("price_per_night"));
    }

    // ---------- BOOKINGS ----------

    /**
     * Books a room inside a transaction. Returns the new booking id,
     * or -1 if the room is not available / does not exist.
     */
    public int bookRoom(String name, String phone, String email, int roomId,
                        LocalDate checkIn, LocalDate checkOut) throws SQLException {
        if (!checkOut.isAfter(checkIn))
            throw new IllegalArgumentException("Check-out must be after check-in");
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                // 1. Lock the room row so two bookings can't race for it
                double price;
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT price_per_night FROM rooms WHERE room_id = ? FOR UPDATE")) {
                    ps.setInt(1, roomId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) { con.rollback(); return -1; }
                        price = rs.getDouble(1);
                    }
                }

                // 2. Check for date overlap
                try (PreparedStatement ps = con.prepareStatement(
                        "SELECT COUNT(*) FROM bookings WHERE room_id = ? AND status = 'CONFIRMED' " +
                        "AND check_in < ? AND check_out > ?")) {
                    ps.setInt(1, roomId);
                    ps.setDate(2, Date.valueOf(checkOut));
                    ps.setDate(3, Date.valueOf(checkIn));
                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0) { con.rollback(); return -1; }
                    }
                }

                // 3. Find existing customer by phone, or create one
                int customerId = findOrCreateCustomer(con, name, phone, email);

                // 4. Insert the booking
                long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
                BigDecimal total = BigDecimal.valueOf(price)
                        .multiply(BigDecimal.valueOf(nights)).setScale(2, java.math.RoundingMode.HALF_UP);
                int bookingId;
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO bookings (customer_id, room_id, check_in, check_out, total_amount) " +
                        "VALUES (?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, customerId);
                    ps.setInt(2, roomId);
                    ps.setDate(3, Date.valueOf(checkIn));
                    ps.setDate(4, Date.valueOf(checkOut));
                    ps.setBigDecimal(5, total);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        bookingId = keys.getInt(1);
                    }
                }
                con.commit();
                return bookingId;
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    private int findOrCreateCustomer(Connection con, String name, String phone, String email)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT customer_id FROM customers WHERE phone = ?")) {
            ps.setString(1, phone);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        try (PreparedStatement ps = con.prepareStatement(
                "INSERT INTO customers (name, phone, email) VALUES (?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, phone);
            ps.setString(3, email);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        }
    }

    /** Changes a CONFIRMED booking to newStatus (CANCELLED or COMPLETED). */
    public boolean updateBookingStatus(int bookingId, String newStatus) throws SQLException {
        if (!"CANCELLED".equals(newStatus) && !"COMPLETED".equals(newStatus))
            throw new IllegalArgumentException("Status must be CANCELLED or COMPLETED");
        String sql = "UPDATE bookings SET status = ? WHERE booking_id = ? AND status = 'CONFIRMED'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, bookingId);
            return ps.executeUpdate() == 1;
        }
    }

    public List<Booking> getBookings(String phoneOrNull) throws SQLException {
        String sql = "SELECT b.booking_id, c.name, c.phone, r.room_number, b.check_in, b.check_out, " +
                     "b.total_amount, b.status FROM bookings b " +
                     "JOIN customers c ON b.customer_id = c.customer_id " +
                     "JOIN rooms r ON b.room_id = r.room_id " +
                     (phoneOrNull != null ? "WHERE c.phone = ? " : "") +
                     "ORDER BY b.booking_id";
        List<Booking> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (phoneOrNull != null) ps.setString(1, phoneOrNull);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Booking(rs.getInt(1), rs.getString(2), rs.getString(3),
                            rs.getString(4), rs.getDate(5).toLocalDate(), rs.getDate(6).toLocalDate(),
                            rs.getDouble(7), rs.getString(8)));
                }
            }
        }
        return list;
    }
}
