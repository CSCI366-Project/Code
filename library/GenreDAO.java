package library;

import java.sql.*;
import java.util.*;

public class GenreDAO {
    private final Connection db;

    public GenreDAO(Connection db) {
        this.db = db;
    }

    public int addGenre(String name) throws SQLException {
        String sql = "INSERT INTO genres (genre_name) VALUES (?) RETURNING genre_id";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setString(1, InputValidator.required(name, 50));
            try (ResultSet r = p.executeQuery()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    public List<Genre> getGenres() throws SQLException {
        return find(null);
    }

    public Optional<Genre> getGenreById(int id) throws SQLException {
        return find(InputValidator.id(id)).stream().findFirst();
    }

    private List<Genre> find(Integer id) throws SQLException {
        List<Genre> result = new ArrayList<>();
        String sql = "SELECT genre_id, genre_name FROM genres"
                + (id == null ? "" : " WHERE genre_id = ?")
                + " ORDER BY genre_name";
        try (PreparedStatement p = db.prepareStatement(sql)) {
            if (id != null) p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) result.add(new Genre(r.getInt(1), r.getString(2)));
            }
        }
        return result;
    }

    public boolean assignGenreToBook(int book, int id) throws SQLException {
        return link("INSERT INTO book_genres (book_id, genre_id) VALUES (?, ?) ON CONFLICT DO NOTHING", book, id);
    }

    public boolean removeGenreFromBook(int book, int id) throws SQLException {
        return link("DELETE FROM book_genres WHERE book_id = ? AND genre_id = ?", book, id);
    }

    private boolean link(String sql, int book, int id) throws SQLException {
        try (PreparedStatement p = db.prepareStatement(sql)) {
            p.setInt(1, InputValidator.id(book));
            p.setInt(2, InputValidator.id(id));
            return p.executeUpdate() == 1;
        }
    }
}
