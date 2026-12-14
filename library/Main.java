
package library;

import java.sql.Date;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        LibraryDao libraryDao = new LibraryDao();
        CheckoutDAO checkoutDao = new CheckoutDAO();
        ReportDAO reportDao = new ReportDAO();
        ReservationDAO reservationDAO = new ReservationDAO();

        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n=== Library System Menu ===");
            System.out.println("1. View Book Catalog Summary");
            System.out.println("2. Add a New Book");
            System.out.println("3. Check Out Books");
            System.out.println("4. Return a Book");
            System.out.println("5. View Current Checkouts");
            System.out.println("6. View Checkout History");
            System.out.println("7. View Reports");
            System.out.println("8. Create a Reservation");
            System.out.println("9. View My Reservations");
            System.out.println("10. Cancel a Reservation");
            System.out.println("11. Exit");
            System.out.print("Choose an option: ");
            
            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {

                    case "1": {
                        List<Book> catalog = libraryDao.getCatalogSummary();

                        if (catalog.isEmpty()) {
                            System.out.println("No books found.");
                        } else {
                            for (Book b : catalog) {
                                System.out.println(b);
                            }
                        }
                        break;
                    }

                    case "2": {
                        System.out.print("Title: ");
                        String title = scanner.nextLine().trim();

                        System.out.print("Publisher: ");
                        String publisher = scanner.nextLine().trim();

                        if (title.isEmpty() || publisher.isEmpty()) {
                            System.out.println("Title and publisher are required.");
                            break;
                        }

                        System.out.print("Release Date (YYYY-MM-DD or blank): ");
                        String dateInput = scanner.nextLine().trim();

                        Date releaseDate = dateInput.isEmpty()
                                ? null : Date.valueOf(dateInput);

                        System.out.print("Description: ");
                        String description = scanner.nextLine().trim();

                        System.out.print("Total Copies: ");
                        int totalCopies = Integer.parseInt(scanner.nextLine().trim());

                        if (totalCopies < 0) {
                            System.out.println("Total copies cannot be negative.");
                            break;
                        }

                        boolean added = libraryDao.addBook(
                                title, publisher, releaseDate,
                                description, totalCopies
                        );

                        System.out.println(
                                added ? "Book added!" : "Book was not added."
                        );
                        break;
                    }

                    case "3": {
                        System.out.print("Enter User ID: ");
                        int userId = Integer.parseInt(scanner.nextLine().trim());

                        System.out.print("How many books would you like to check out? ");
                        int numberOfBooks = Integer.parseInt(scanner.nextLine().trim());

                        if (numberOfBooks <= 0) {
                            System.out.println("Enter at least one book.");
                            break;
                        }

                        List<Integer> bookIds = new ArrayList<>();

                        for (int i = 0; i < numberOfBooks; i++) {
                            System.out.print("Enter Book ID " + (i + 1) + ": ");
                            int bookId = Integer.parseInt(scanner.nextLine().trim());
                            bookIds.add(bookId);
                        }

                        List<Integer> checkoutIds =
                                checkoutDao.checkoutBooks(userId, bookIds);

                        System.out.println("Books checked out successfully!");

                        for (int id : checkoutIds) {
                            System.out.println("Checkout ID: " + id);
                        }
                        break;
                    }

                    case "4": {
                        System.out.print("Enter Checkout ID: ");
                        int checkoutId = Integer.parseInt(scanner.nextLine().trim());

                        boolean returned = checkoutDao.returnBook(checkoutId);

                        if (returned) {
                            System.out.println("Book returned successfully!");
                        } else {
                            System.out.println(
                                    "Checkout not found or book already returned."
                            );
                        }
                        break;
                    }

                    case "5": {
                        System.out.print("Enter User ID: ");
                        int userId = Integer.parseInt(scanner.nextLine().trim());

                        System.out.println("Sort by:");
                        System.out.println("1. Due Date");
                        System.out.println("2. Book Title");
                        System.out.print("Choose an option: ");

                        String sortChoice = scanner.nextLine().trim();

                        String sortBy = sortChoice.equals("2")
                                ? "title" : "due_date";

                        List<Checkout> checkouts =
                                checkoutDao.getCurrentCheckouts(userId, sortBy);

                        if (checkouts.isEmpty()) {
                            System.out.println("No current checkouts found.");
                        } else {
                            for (Checkout c : checkouts) {
                                System.out.println(c);
                            }
                        }
                        break;
                    }

                    case "6": {
                        System.out.print("Enter User ID: ");
                        int userId = Integer.parseInt(scanner.nextLine().trim());

                        List<Checkout> history =
                                checkoutDao.getCheckoutHistory(userId);

                        if (history.isEmpty()) {
                            System.out.println("No checkout history found.");
                        } else {
                            for (Checkout c : history) {
                                System.out.println(c);
                            }
                        }
                        break;
                    }

                    case "7": {
                        boolean viewingReports = true;

                        while (viewingReports) {
                            System.out.println("\n=== Library Reports ===");
                            System.out.println("1. Total Books Checked Out");
                            System.out.println("2. Most Popular Books");
                            System.out.println("3. Most Active Users");
                            System.out.println("4. Back to Main Menu");
                            System.out.print("Choose an option: ");

                            String reportChoice = scanner.nextLine().trim();

                            switch (reportChoice) {
                                case "1":
                                    int total = reportDao.getTotalBooksCheckedOut();
                                    System.out.println(
                                        "Total Books Currently Checked Out: " + total
                                    );
                                    break;

                                case "2":
                                    reportDao.getMostPopularBooks();
                                    break;

                                case "3":
                                    reportDao.getMostActiveUsers();
                                    break;

                                case "4":
                                    viewingReports = false;
                                    break;

                                default:
                                    System.out.println("Invalid option. Please enter 1-4.");
                            }
                        }
                        break;
                    }


                    case "8": {
                        System.out.print("Enter User ID: ");
                        int userId = Integer.parseInt(scanner.nextLine().trim());

                        System.out.print("Enter Book ID: ");
                        int bookId = Integer.parseInt(scanner.nextLine().trim());

                        boolean reserved =
                                reservationDAO.createReservation(userId, bookId);

                        if (reserved) {
                            System.out.println("Reservation created successfully!");
                        } else {
                            System.out.println("Reservation could not be created.");
                        }
                        break;
                    }

                    case "9": {
                        System.out.print("Enter User ID: ");
                        int userId = Integer.parseInt(scanner.nextLine().trim());

                        List<Reservation> reservations =
                                reservationDAO.getReservationsForUser(userId);

                        if (reservations.isEmpty()) {
                            System.out.println("No reservations found.");
                        } else {
                            for (Reservation r : reservations) {
                                System.out.println(r);
                            }
                        }
                        break;
                    }

                    case "10": {
                        System.out.print("Enter Reservation ID: ");
                        int reservationId =
                                Integer.parseInt(scanner.nextLine().trim());

                        boolean cancelled =
                                reservationDAO.cancelReservation(reservationId);

                        if (cancelled) {
                            System.out.println("Reservation cancelled successfully!");
                        } else {
                            System.out.println(
                                "Reservation not found or already cancelled."
                            );
                        }
                        break;
                    }

                    case "11":
                        running = false;
                        System.out.println("Goodbye!");
                        break;
                    default:
                        System.out.println("Invalid option. Please enter 1-11.");
                }

            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");

            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input: " + e.getMessage());

            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }

        scanner.close();
    }
}
