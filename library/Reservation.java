package library;

import java.sql.Date;

public class Reservation {

    private int reservationId;
    private int userId;
    private int bookId;
    private String bookTitle;
    private Date reservationDate;
    private String status;

    public Reservation(int reservationId, int userId, int bookId,
                       String bookTitle, Date reservationDate,
                       String status) {
        this.reservationId = reservationId;
        this.userId = userId;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.reservationDate = reservationDate;
        this.status = status;
    }

    public int getReservationId() {
        return reservationId;
    }

    public int getUserId() {
        return userId;
    }

    public int getBookId() {
        return bookId;
    }

    public String getBookTitle() {
        return bookTitle;
    }

    public Date getReservationDate() {
        return reservationDate;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return String.format(
            "Reservation #%d | Book: %s | Date: %s | Status: %s",
            reservationId,
            bookTitle,
            reservationDate,
            status
        );
    }
}