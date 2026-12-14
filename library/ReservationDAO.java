
package library;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReservationDAO {

    // Create a reservation if no copies of the book are available.
    public boolean createReservation(int userId, int bookId)
            throws SQLException {

        if (userId <= 0 || bookId <= 0) {
            throw new IllegalArgumentException(
                "User ID and Book ID must be positive."
            );
        }

        String lockBookSql =
            "SELECT total_copies FROM books WHERE book_id = ? FOR UPDATE";

        String availabilitySql =
            "SELECT COUNT(*) FROM checkouts " +
            "WHERE book_id = ? AND return_date IS NULL";

        String duplicateSql =
            "SELECT COUNT(*) FROM reservations " +
            "WHERE user_id = ? AND book_id = ? AND status = 'PENDING'";

        String insertSql =
            "INSERT INTO reservations (user_id, book_id) " +
            "VALUES (?, ?)";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                int totalCopies;

                // Lock the book row to prevent simultaneous reservations
                // from checking availability at the same time.
                try (PreparedStatement stmt =
                         conn.prepareStatement(lockBookSql)) {

                    stmt.setInt(1, bookId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Book not found.");
                        }

                        totalCopies = rs.getInt("total_copies");
                    }
                }

                int checkedOutCopies;

                try (PreparedStatement stmt =
                         conn.prepareStatement(availabilitySql)) {

                    stmt.setInt(1, bookId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        rs.next();
                        checkedOutCopies = rs.getInt(1);
                    }
                }

                if (checkedOutCopies < totalCopies) {
                    throw new SQLException(
                        "A copy is available. Please check out the book instead."
                    );
                }

                // Do not allow duplicate pending reservations.
                try (PreparedStatement stmt =
                         conn.prepareStatement(duplicateSql)) {

                    stmt.setInt(1, userId);
                    stmt.setInt(2, bookId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        rs.next();

                        if (rs.getInt(1) > 0) {
                            throw new SQLException(
                                "You already have a pending reservation for this book."
                            );
                        }
                    }
                }

                try (PreparedStatement stmt =
                         conn.prepareStatement(insertSql)) {

                    stmt.setInt(1, userId);
                    stmt.setInt(2, bookId);

                    boolean success = stmt.executeUpdate() > 0;
                    conn.commit();
                    return success;
                }

            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // Get all reservations belonging to a user.
    public List<Reservation> getReservationsForUser(int userId)
            throws SQLException {

        if (userId <= 0) {
            throw new IllegalArgumentException("User ID must be positive.");
        }

        String sql =
            "SELECT r.reservation_id, r.user_id, r.book_id, " +
            "b.title, r.reservation_date, r.status " +
            "FROM reservations r " +
            "JOIN books b ON r.book_id = b.book_id " +
            "WHERE r.user_id = ? " +
            "ORDER BY r.reservation_date DESC, r.reservation_id DESC";

        List<Reservation> reservations = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    reservations.add(new Reservation(
                        rs.getInt("reservation_id"),
                        rs.getInt("user_id"),
                        rs.getInt("book_id"),
                        rs.getString("title"),
                        rs.getDate("reservation_date"),
                        rs.getString("status")
                    ));
                }
            }
        }

        return reservations;
    }

    // Cancel a reservation if it is still pending.
    public boolean cancelReservation(int reservationId)
            throws SQLException {

        if (reservationId <= 0) {
            throw new IllegalArgumentException(
                "Reservation ID must be positive."
            );
        }

        String sql =
            "UPDATE reservations " +
            "SET status = 'CANCELLED' " +
            "WHERE reservation_id = ? AND status = 'PENDING'";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, reservationId);

            return stmt.executeUpdate() > 0;
        }
    }
}
