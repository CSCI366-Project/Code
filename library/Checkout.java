
package library;

import java.sql.Date;

public class Checkout {
    private int checkoutId;
    private int userId;
    private int bookId;
    private String bookTitle;
    private Date checkoutDate;
    private Date dueDate;
    private Date returnDate;

    public Checkout(int checkoutId, int userId, int bookId,
                    String bookTitle, Date checkoutDate,
                    Date dueDate, Date returnDate) {
        this.checkoutId = checkoutId;
        this.userId = userId;
        this.bookId = bookId;
        this.bookTitle = bookTitle;
        this.checkoutDate = checkoutDate;
        this.dueDate = dueDate;
        this.returnDate = returnDate;
    }

    public int getCheckoutId() {
        return checkoutId;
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

    public Date getCheckoutDate() {
        return checkoutDate;
    }

    public Date getDueDate() {
        return dueDate;
    }

    public Date getReturnDate() {
        return returnDate;
    }

    @Override
    public String toString() {
        return String.format(
            "Checkout #%d | Book: %s | Checkout: %s | Due: %s | Returned: %s",
            checkoutId,
            bookTitle,
            checkoutDate,
            dueDate,
            returnDate == null ? "Not returned" : returnDate
        );
    }
}
