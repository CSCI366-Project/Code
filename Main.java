package library;

import java.sql.Date;
import java.sql.SQLException;
import java.util.List;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        LibraryDao libraryDao = new LibraryDao();
        Scanner scanner = new Scanner(System.in);
        boolean running = true;

        while (running) {
            System.out.println("\n=== Library System Menu ===");
            System.out.println("1. View Book Catalog Summary");
            System.out.println("2. Add a New Book");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");

            String choice = scanner.nextLine().trim();

            try {
                switch (choice) {
                    case "1":
                        List<Book> catalog = libraryDao.getCatalogSummary();
                        if (catalog.isEmpty()) {
                            System.out.println("No books found.");
                        } else {
                            for (Book b : catalog) {
                                System.out.println(b);
                            }
                        }
                        break;

                    case "2":
                        System.out.print("Title: ");
                        String title = scanner.nextLine().trim();
                        System.out.print("Publisher: ");
                        String publisher = scanner.nextLine().trim();
                        System.out.print("Release Date (YYYY-MM-DD or blank): ");
                        String dateInput = scanner.nextLine().trim();
                        Date releaseDate = dateInput.isEmpty() ? null : Date.valueOf(dateInput);
                        System.out.print("Description: ");
                        String description = scanner.nextLine().trim();
                        System.out.print("Total Copies: ");
                        int totalCopies = Integer.parseInt(scanner.nextLine().trim());

                        if (totalCopies < 0) {
                            System.out.println("Total copies cannot be negative.");
                            break;
                        }

                        boolean added = libraryDao.addBook(title, publisher, releaseDate, description, totalCopies);
                        System.out.println(added ? "Book added!" : "Book was not added.");
                        break;

                    case "3":
                        running = false;
                        System.out.println("Goodbye!");
                        break;

                    default:
                        System.out.println("Invalid option. Please enter 1, 2, or 3.");
                }
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number for copies.");
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid date format. Use YYYY-MM-DD.");
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            }
        }

        scanner.close();
    }
}
