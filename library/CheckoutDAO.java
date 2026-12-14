
package library;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Date;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class CheckoutDAO {

    // Check out one or more books for a user.
    // All requested books are checked out together or none are.
    public List<Integer> checkoutBooks(int userId, List<Integer> bookIds)
            throws SQLException {

        if (bookIds == null || bookIds.isEmpty()) {
            throw new IllegalArgumentException("Select at least one book.");
        }

        Map<Integer, Integer> requestedCopies = new HashMap<>();

        for (Integer bookId : bookIds) {
            if (bookId == null || bookId <= 0) {
                throw new IllegalArgumentException("Invalid book ID.");
            }

            requestedCopies.merge(bookId, 1, Integer::sum);
        }

        List<Integer> checkoutIds = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);

            try {
                // Verify the user exists and lock their account.
                String userSql =
                    "SELECT user_id FROM users WHERE user_id = ? FOR UPDATE";

                try (PreparedStatement stmt = conn.prepareStatement(userSql)) {
                    stmt.setInt(1, userId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("User not found.");
                        }
                    }
                }

                // Check whether the user has an account hold.
                String holdSql =
                    "SELECT COUNT(*) FROM checkouts " +
                    "WHERE user_id = ? AND return_date IS NULL " +
                    "AND checkout_date <= CURRENT_DATE - 30";

                try (PreparedStatement stmt = conn.prepareStatement(holdSql)) {
                    stmt.setInt(1, userId);

                    try (ResultSet rs = stmt.executeQuery()) {
                        rs.next();

                        if (rs.getInt(1) > 0) {
                            throw new SQLException(
                                "Account on hold. Return overdue books first."
                            );
                        }
                    }
                }

                // Check availability for each requested book.
                String bookSql =
                    "SELECT total_copies FROM books " +
                    "WHERE book_id = ? FOR UPDATE";

                String countSql =
                    "SELECT COUNT(*) FROM checkouts " +
                    "WHERE book_id = ? AND return_date IS NULL";

                for (Map.Entry<Integer, Integer> entry :
                        requestedCopies.entrySet()) {

                    int bookId = entry.getKey();
                    int requested = entry.getValue();
                    int totalCopies;

                    try (PreparedStatement stmt = conn.prepareStatement(bookSql)) {
                        stmt.setInt(1, bookId);

                        try (ResultSet rs = stmt.executeQuery()) {
                            if (!rs.next()) {
                                throw new SQLException(
                                    "Book ID " + bookId + " not found."
                                );
                            }

                            totalCopies = rs.getInt("total_copies");
                        }
                    }

                    int checkedOut;

                    try (PreparedStatement stmt = conn.prepareStatement(countSql)) {
                        stmt.setInt(1, bookId);

                        try (ResultSet rs = stmt.executeQuery()) {
                            rs.next();
                            checkedOut = rs.getInt(1);
                        }
                    }

                    int available = totalCopies - checkedOut;

                    if (available < requested) {
                        throw new SQLException(
                            "Not enough copies available for book ID " + bookId +
                            ". Available: " + available
                        );
                    }
                }

                // Insert checkout records.
                LocalDate checkoutDate = LocalDate.now();
                LocalDate dueDate = checkoutDate.plusMonths(1);

                String insertSql =
                    "INSERT INTO checkouts " +
                    "(user_id, book_id, checkout_date, due_date) " +
                    "VALUES (?, ?, ?, ?)";

                try (PreparedStatement stmt = conn.prepareStatement(
                        insertSql, Statement.RETURN_GENERATED_KEYS)) {

                    for (Integer bookId : bookIds) {
                        stmt.setInt(1, userId);
                        stmt.setInt(2, bookId);
                        stmt.setDate(3, Date.valueOf(checkoutDate));
                        stmt.setDate(4, Date.valueOf(dueDate));

                        stmt.executeUpdate();

                        try (ResultSet keys = stmt.getGeneratedKeys()) {
                            if (keys.next()) {
                                checkoutIds.add(keys.getInt(1));
                            }
                        }
                    }
                }

                conn.commit();
                return checkoutIds;

            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    // Return a checked-out book.
    public boolean returnBook(int checkoutId) throws SQLException {

        String sql =
            "UPDATE checkouts SET return_date = CURRENT_DATE " +
            "WHERE checkout_id = ? AND return_date IS NULL";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, checkoutId);

            return stmt.executeUpdate() > 0;
        }
    }

    // Get current checkouts for a user.
    // Sort by "due_date" or "title".
    public List<Checkout> getCurrentCheckouts(int userId, String sortBy)
            throws SQLException {

        String orderBy;

        if ("title".equalsIgnoreCase(sortBy)) {
            orderBy = "b.title";
        } else {
            orderBy = "c.due_date";
        }

        String sql =
            "SELECT c.checkout_id, c.user_id, c.book_id, b.title, " +
            "c.checkout_date, c.due_date, c.return_date " +
            "FROM checkouts c " +
            "JOIN books b ON c.book_id = b.book_id " +
            "WHERE c.user_id = ? AND c.return_date IS NULL " +
            "ORDER BY " + orderBy;

        return getCheckouts(sql, userId);
    }

    // Get all previous and current checkouts for a user.
    public List<Checkout> getCheckoutHistory(int userId)
            throws SQLException {

        String sql =
            "SELECT c.checkout_id, c.user_id, c.book_id, b.title, " +
            "c.checkout_date, c.due_date, c.return_date " +
            "FROM checkouts c " +
            "JOIN books b ON c.book_id = b.book_id " +
            "WHERE c.user_id = ? " +
            "ORDER BY c.checkout_date DESC";

        return getCheckouts(sql, userId);
    }

    // Shared method for retrieving checkout records.
    private List<Checkout> getCheckouts(String sql, int userId)
            throws SQLException {

        List<Checkout> checkouts = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    checkouts.add(new Checkout(
                        rs.getInt("checkout_id"),
                        rs.getInt("user_id"),
                        rs.getInt("book_id"),
                        rs.getString("title"),
                        rs.getDate("checkout_date"),
                        rs.getDate("due_date"),
                        rs.getDate("return_date")
                    ));
                }
            }
        }

        return checkouts;
    }

    // Check whether a user currently needs an account hold.
    public boolean hasAccountHold(int userId) throws SQLException {

        String sql =
            "SELECT EXISTS (" +
            "SELECT 1 FROM checkouts " +
            "WHERE user_id = ? " +
            "AND return_date IS NULL " +
            "AND checkout_date <= CURRENT_DATE - 30" +
            ")";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);

            try (ResultSet rs = stmt.executeQuery()) {
                rs.next();
                return rs.getBoolean(1);
            }
        }
    }
}
