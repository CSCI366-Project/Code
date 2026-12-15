package library;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import static library.InputValidator.*;

public class BookMenu {
    private final BookDAO books;
    private final AuthorDAO authors;
    private final GenreDAO genres;
    private final Scanner in;

    private BookMenu(Connection db, Scanner input) {
        books = new BookDAO(db);
        authors = new AuthorDAO(db);
        genres = new GenreDAO(db);
        in = input;
    }

    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            displayMenu(input);
        }
    }

    public static void displayMenu(Scanner input) {
        String user = System.getenv("DB_USER");
        String password = System.getenv("DB_PASSWORD");
        String url = System.getenv().getOrDefault("DB_URL", "jdbc:postgresql://localhost:5432/library_db");
        if (user == null || user.trim().isEmpty() || password == null || password.isEmpty()) {
            System.out.println("Set DB_USER and DB_PASSWORD in your local run configuration.");
            return;
        }
        try (Connection db = DriverManager.getConnection(url, user, password)) {
            try (Statement s = db.createStatement()) {
                s.execute("SET search_path TO pg_catalog, public");
                try (ResultSet r = s.executeQuery("SELECT pg_has_role(current_user,'catalog_librarian','USAGE'), "
                        + "pg_has_role(current_user,'catalog_reader','USAGE'), rolsuper "
                        + "FROM pg_roles WHERE rolname=current_user")) {
                    if (!r.next() || r.getBoolean(3) || !r.getBoolean(2)) {
                        System.out.println("Use a dedicated catalog login without superuser privileges.");
                        return;
                    }
                    boolean staff = r.getBoolean(1);
                    new BookMenu(db, input).run(staff);
                }
            }
        } catch (SQLException e) {
            System.out.println("Check database settings, JDBC driver and catalog permissions.");
        } catch (NoSuchElementException e) {
            System.out.println("Input closed.");
        }
    }

    private void run(boolean staff) {
    while (true) {
        System.out.println("\nBOOK MANAGEMENT");
        System.out.println("--------------------------------------------------------------------");

        System.out.printf("%-22s %-22s %-22s%n",
                "1. Catalog", "2. Search", "3. Details");

        if (staff) {
            System.out.printf("%-22s %-22s %-22s%n",
                    "4. Add Book", "5. Replace Details", "6. Set Inventory");

            System.out.printf("%-22s %-22s %-22s%n",
                    "7. Delete Book", "8. Authors", "9. Add Author");

            System.out.printf("%-22s %-22s %-22s%n",
                    "10. Link Author", "11. Unlink Author", "12. Genres");

            System.out.printf("%-22s %-22s %-22s%n",
                    "13. Add Genre", "14. Link Genre", "15. Unlink Genre");

        } else {
            System.out.printf("%-22s %-22s%n",
                    "8. Authors", "12. Genres");
        }

        System.out.printf("%-22s %-22s%n",
                "16. Summary", "17. Exit");

        System.out.println("--------------------------------------------------------------------");

        int choice = number(in, "Choice: ", 1, 17);

        if (choice == 17) {
            return;
        }

        // Restrict management functions to librarians
        if (!staff && !Arrays.asList(1, 2, 3, 8, 12, 16).contains(choice)) {
            System.out.println("Librarian access required.");
            continue;
        }

        try {
            handle(choice);

        } catch (DateTimeParseException e) {
            System.out.println("Invalid date. Use YYYY-MM-DD.");

        } catch (NumberFormatException e) {
            System.out.println("Enter positive IDs separated by commas.");

        } catch (IllegalArgumentException e) {
            System.out.println("Check lengths, required fields and positive IDs.");

        } catch (SQLException e) {
            String code = e.getSQLState();

            if ("23503".equals(code)) {
                System.out.println("Missing ID or protected checkout/reservation history.");
            } else if ("23505".equals(code)) {
                System.out.println("That entry already exists.");
            } else if ("42501".equals(code)) {
                System.out.println("Permission denied.");
            } else {
                System.out.println("Database operation failed. Check your connection and permissions.");

                if (code != null && code.startsWith("08")) {
                    return;
                }
            }
        }
    }
}
    private int askId(String name) {
        return number(in, name + " ID: ", 1, Integer.MAX_VALUE);
    }

    private void show(List<?> rows) {
        if (rows.isEmpty()) System.out.println("No results.");
        rows.forEach(System.out::println);
    }

    private void changed(boolean ok) {
        System.out.println(ok ? "Saved." : "No change. Check IDs, existing links or active loans.");
    }

    private void handle(int c) throws SQLException {
        switch (c) {
            case 1: show(books.getCatalogSummary()); return;
            case 2: show(books.searchBooks(line(in, "Title, author or genre: "),
                                           confirm(in, "Available only?"))); return;
            case 4: details(0); return;
            case 8: show(authors.getAuthors()); return;
            case 9: System.out.println("Author ID: " + authors.addAuthor(
                        line(in, "First name: "), line(in, "Last name: "))); return;
            case 12: show(genres.getGenres()); return;
            case 13: System.out.println("Genre ID: " + genres.addGenre(line(in, "Genre: "))); return;
            case 16: System.out.println(books.getInventorySummary()); return;
            default: break;
        }
        int book = askId("Book");
        Optional<String> info = books.getBookById(book);
        System.out.println(info.orElse("Book not found."));
        if (!info.isPresent()) return;
        switch (c) {
            case 5: details(book); break;
            case 6: changed(books.updateInventory(book, number(in, "New total: ", 0, Integer.MAX_VALUE))); break;
            case 7: if (confirm(in, "Delete this book permanently?")) changed(books.deleteBook(book)); break;
            case 10: case 11:
                show(authors.getAuthors());
                int a = askId("Author");
                if (c == 10) changed(authors.assignAuthorToBook(book, a));
                else if (confirm(in, "Remove author link?")) changed(authors.removeAuthorFromBook(book, a));
                break;
            case 14: case 15:
                show(genres.getGenres());
                int g = askId("Genre");
                if (c == 14) changed(genres.assignGenreToBook(book, g));
                else if (confirm(in, "Remove genre link?")) changed(genres.removeGenreFromBook(book, g));
                break;
            default: break; // Option 3 already displayed the details.
        }
    }

    private void details(int book) throws SQLException {
        String title = required(line(in, "Title: "), 200);
        String publisher = required(line(in, "Publisher: "), 100);
        LocalDate date = date(in);
        String desc = line(in, "Description (blank clears): ");
        if (book != 0) {
            if (confirm(in, "Replace all four fields?"))
                changed(books.updateBook(book, title, publisher, date, desc));
            return;
        }
        int copies = number(in, "Total copies: ", 0, Integer.MAX_VALUE);
        show(authors.getAuthors());
        Set<Integer> a = ids(line(in, "Author IDs separated by commas: "));
        show(genres.getGenres());
        Set<Integer> g = ids(line(in, "Genre IDs separated by commas: "));
        System.out.println("Book ID: " + books.addBook(title, publisher, date, desc, copies, a, g));
    }
}
