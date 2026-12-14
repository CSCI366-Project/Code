package library;

public class Book {
    private int bookId;
    private String title;
    private String publisher;
    private int totalCopies;
    private int availableCopies;
    private String authors;
    private String genres;

    public Book(int bookId, String title, String publisher, int totalCopies,
                int availableCopies, String authors, String genres) {
        this.bookId = bookId;
        this.title = title;
        this.publisher = publisher;
        this.totalCopies = totalCopies;
        this.availableCopies = availableCopies;
        this.authors = authors;
        this.genres = genres;
    }

    @Override
    public String toString() {
        return String.format(
            "[#%d] %s | Publisher: %s | Authors: %s | Genres: %s | Available: %d/%d",
            bookId, title, publisher, authors, genres, availableCopies, totalCopies
        );
    }
}
