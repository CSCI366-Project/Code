package library;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ReportDAO {
    public int getTotalBooksCheckedOut() throws SQLException {
    String sql =
        "SELECT COUNT(*) FROM checkouts " +
        "WHERE return_date IS NULL";

    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        if (rs.next()) {
            return rs.getInt(1);
        }
    }

    return 0;
}
public void getMostPopularBooks() throws SQLException {
    String sql =
        "SELECT b.book_id, b.title, COUNT(c.checkout_id) AS checkout_count " +
        "FROM books b " +
        "JOIN checkouts c ON b.book_id = c.book_id " +
        "GROUP BY b.book_id, b.title " +
        "ORDER BY checkout_count DESC";

    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        System.out.println("\n--- Most Popular Books ---");

        while (rs.next()) {
            System.out.println(
                rs.getString("title") +
                " | Total Checkouts: " +
                rs.getInt("checkout_count")
            );
        }
    }
}
public void getMostActiveUsers() throws SQLException {
    String sql =
        "SELECT u.user_id, u.first_name, u.last_name, " +
        "COUNT(c.checkout_id) AS checkout_count " +
        "FROM users u " +
        "JOIN checkouts c ON u.user_id = c.user_id " +
        "GROUP BY u.user_id, u.first_name, u.last_name " +
        "ORDER BY checkout_count DESC";

    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql);
         ResultSet rs = stmt.executeQuery()) {

        System.out.println("\n--- Most Active Users ---");

        while (rs.next()) {
            System.out.println(
                rs.getString("first_name") + " " +
                rs.getString("last_name") +
                " | Total Checkouts: " +
                rs.getInt("checkout_count")
            );
        }
    }
}
}
