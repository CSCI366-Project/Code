package library;

import java.time.LocalDate;
import java.util.*;

public final class InputValidator {
    private InputValidator() {}

    public static String required(String value, int max) {
        if (value == null || value.trim().isEmpty() || value.trim().length() > max)
            throw new IllegalArgumentException("Enter 1 to " + max + " characters.");
        return value.trim();
    }

    public static int id(int value) {
        if (value < 1) throw new IllegalArgumentException("IDs must be positive.");
        return value;
    }

    public static int number(Scanner in, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                int n = Integer.parseInt(in.nextLine().trim());
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException ignored) {
                // Explain the valid range and retry.
            }
            System.out.println("Enter a whole number from " + min + " to " + max + ".");
        }
    }

    public static String line(Scanner in, String prompt) {
        System.out.print(prompt);
        return in.nextLine().trim();
    }

    public static boolean confirm(Scanner in, String prompt) {
        return line(in, prompt + " (Y/N): ").equalsIgnoreCase("Y");
    }

    public static LocalDate date(Scanner in) {
        String s = line(in, "Release date (YYYY-MM-DD or blank): ");
        return s.isEmpty() ? null : LocalDate.parse(s);
    }

    public static Set<Integer> ids(String input) {
        Set<Integer> result = new LinkedHashSet<>();
        for (String s : input.split(",", -1)) result.add(id(Integer.parseInt(s.trim())));
        return result;
    }
}
