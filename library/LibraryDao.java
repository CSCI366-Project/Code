package library;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class LibraryDao {

    public List<Book> getCatalogSummary() throws SQLException {
        String sql = "SELECT book_id, title, publisher, total_copies, available_copies, authors, genres " +
                     "FROM book_catalog_summary_view ORDER BY book_id";
        List<Book> books = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                books.add(new Book(
                    rs.getInt("book_id"),
                    rs.getString("title"),
                    rs.getString("publisher"),
                    rs.getInt("total_copies"),
                    rs.getInt("available_copies"),
                    rs.getString("authors"),
                    rs.getString("genres")
                ));
            }
        }
        return books;
    }

    public boolean addBook(String title, String publisher, Date releaseDate,
                           String description, int totalCopies) throws SQLException {
        String sql = "INSERT INTO books (title, publisher, release_date, description, total_copies) " +
                     "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, title);
            stmt.setString(2, publisher);
            stmt.setDate(3, releaseDate);
            stmt.setString(4, description);
            stmt.setInt(5, totalCopies);

            return stmt.executeUpdate() > 0;
        }
    }
}
