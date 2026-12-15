package library;

import java.sql.*;
import java.util.*;

public class AuthorDAO {
    private final Connection db;

    public AuthorDAO(Connection db) {
        this.db = db;
    }

    public int addAuthor(String first, String last) throws SQLException {
        String sql = "INSERT INTO authors (first_name, last_name) VALUES (?, ?) RETURNING author_id";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setString(1, InputValidator.required(first, 50));
            p.setString(2, InputValidator.required(last, 50));
            try (ResultSet r = p.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    public List<Author> getAuthors() throws SQLException {
        return find(null);
    }

    public Optional<Author> getAuthorById(int id) throws SQLException {
        return find(InputValidator.id(id)).stream().findFirst();
    }

    private List<Author> find(Integer id) throws SQLException {
        List<Author> result = new ArrayList<>();
        String sql = "SELECT author_id, first_name, last_name FROM authors"
                + (id == null ? "" : " WHERE author_id = ?")
                + " ORDER BY last_name, first_name";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            if (id != null) p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) result.add(new Author(r.getInt(1), r.getString(2), r.getString(3)));
            }
        }
        return result;
    }

    public boolean assignAuthorToBook(int book, int id) throws SQLException {
        return link("INSERT INTO book_authors (book_id, author_id) VALUES (?, ?) ON CONFLICT DO NOTHING", book, id);
    }

    public boolean removeAuthorFromBook(int book, int id) throws SQLException {
        return link("DELETE FROM book_authors WHERE book_id = ? AND author_id = ?", book, id);
    }

    private boolean link(String sql, int book, int id) throws SQLException {
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setInt(1, InputValidator.id(book));
            p.setInt(2, InputValidator.id(id));
            return p.executeUpdate() == 1;
        }
    }
}
