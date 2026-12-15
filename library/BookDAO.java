package library;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;

public class BookDAO {
    private final Connection db;

    public BookDAO(Connection db) {
        this.db = db;
    }

    public List<Book> getCatalogSummary() throws SQLException {
        return searchBooks("", false);
    }

    public List<Book> searchBooks(String keyword, boolean availableOnly) throws SQLException {
        // strpos treats percent and underscore as literal characters.
        String sql = "SELECT * FROM book_catalog_summary_view WHERE "
                + "(strpos(lower(title), lower(?)) > 0 OR strpos(lower(authors), lower(?)) > 0 "
                + "OR strpos(lower(genres), lower(?)) > 0) AND (NOT ? OR available_copies > 0) "
                + "ORDER BY title, book_id";
        List<Book> result = new ArrayList<>();
        try (PreparedStatement p = db.prepareStatement(sql)) {
            for (int i = 1; i <= 3; i++) p.setString(i, keyword.trim());
            p.setBoolean(4, availableOnly);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) result.add(map(r));
            }
        }
        return result;
    }

    private Book map(ResultSet r) throws SQLException {
        String authors = r.getString("authors");
        return new Book(r.getInt("book_id"), r.getString("title"), r.getString("publisher"),
                r.getInt("total_copies"), r.getInt("available_copies"),
                authors.trim().isEmpty() ? "Unknown Author" : authors, r.getString("genres"));
    }

    public Optional<String> getBookById(int id) throws SQLException {
        String sql = "SELECT * FROM book_catalog_summary_view WHERE book_id = ?";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setInt(1, InputValidator.id(id));
            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) return Optional.empty();
                return Optional.of(map(r) + " | Release: " + Objects.toString(r.getDate("release_date"), "Unknown")
                        + " | Description: " + Objects.toString(r.getString("description"), "None"));
            }
        }
    }

    private interface Work<T> { T run() throws SQLException; }

    // The menu owns this connection. Never commit a caller's unfinished transaction.
    private <T> T transaction(Work<T> work) throws SQLException {
        if (!db.getAutoCommit()) throw new SQLException("Expected auto-commit.");
        db.setAutoCommit(false);
        try {
            T result = work.run();
            db.commit();
            return result;
        } catch (SQLException | RuntimeException ex) {
            db.rollback();
            throw ex;
        } finally {
            db.setAutoCommit(true);
        }
    }

    private void metadata(PreparedStatement p, String title, String publisher,
                          LocalDate date, String description) throws SQLException {
        p.setString(1, InputValidator.required(title, 200));
        p.setString(2, InputValidator.required(publisher, 100));
        p.setObject(3, date, Types.DATE);
        p.setString(4, description);
    }

    public int addBook(String title, String publisher, LocalDate date, String description,
                       int copies, Set<Integer> authors, Set<Integer> genres) throws SQLException {
        if (copies < 0 || authors.isEmpty() || genres.isEmpty())
            throw new IllegalArgumentException("Use nonnegative copies and select an author and genre.");
        return transaction(() -> {
            String sql = "INSERT INTO books (title,publisher,release_date,description,total_copies) "
                    + "VALUES (?,?,?,?,?) RETURNING book_id";
            int id;
            try (PreparedStatement p = db.prepareStatement(sql)) {
                metadata(p, title, publisher, date, description);
                p.setInt(5, copies);
                try (ResultSet r = p.executeQuery()) {
                    r.next();
                    id = r.getInt(1);
                }
            }
            AuthorDAO a = new AuthorDAO(db);
            GenreDAO g = new GenreDAO(db);
            for (int author : authors) a.assignAuthorToBook(id, author);
            for (int genre : genres) g.assignGenreToBook(id, genre);
            return id;
        });
    }

    public boolean updateBook(int id, String title, String publisher, LocalDate date,
                              String description) throws SQLException {
        String sql = "UPDATE books SET title=?, publisher=?, release_date=?, description=? WHERE book_id=?";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            metadata(p, title, publisher, date, description);
            p.setInt(5, InputValidator.id(id));
            return p.executeUpdate() == 1;
        }
    }

    public boolean updateInventory(int id, int copies) throws SQLException {
        if (copies < 0) throw new IllegalArgumentException("Negative inventory.");
        return transaction(() -> {
            // CheckoutDAO locks the same row before counting active loans.
            try (PreparedStatement p = db.prepareStatement("SELECT book_id FROM books WHERE book_id=? FOR UPDATE")) {
                p.setInt(1, InputValidator.id(id));
                try (ResultSet r = p.executeQuery()) {
                    if (!r.next()) return false;
                }
            }
            String sql = "UPDATE books SET total_copies=? WHERE book_id=? AND ? >= "
                    + "(SELECT count(*) FROM checkouts WHERE book_id=? AND return_date IS NULL)";
            try (PreparedStatement p = db.prepareStatement(sql)) {
                p.setInt(1, copies);
                p.setInt(2, id);
                p.setInt(3, copies);
                p.setInt(4, id);
                return p.executeUpdate() == 1;
            }
        });
    }

    public boolean deleteBook(int id) throws SQLException {
        // Foreign keys reject deletion if any checkout or reservation references this book.
        try (PreparedStatement p = db.prepareStatement("DELETE FROM books WHERE book_id=?")) {
            p.setInt(1, InputValidator.id(id));
            return p.executeUpdate() == 1;
        }
    }

    public String getInventorySummary() throws SQLException {
        String sql = "SELECT count(*), sum(total_copies), sum(available_copies), "
                + "sum(checked_out_copies) FROM book_catalog_summary_view";
        try (PreparedStatement p = db.prepareStatement(sql); ResultSet r = p.executeQuery()) {
            r.next();
            return String.format("Titles: %d | Copies: %d | Available: %d | On loan: %d",
                    r.getLong(1), r.getLong(2), r.getLong(3), r.getLong(4));
        }
    }
}
