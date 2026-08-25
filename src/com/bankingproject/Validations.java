package com.bankingproject;
 
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.Scanner;
import java.util.regex.Pattern;
 
public class Validations {
 
    // Email must end in ".com" specifically (per requirement) — anything before that
    // follows normal local-part@domain rules.
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[\\w-]+\\.com$");
 
    // Exactly 10 digits, nothing else (no spaces, +, or dashes).
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9]{10}$");
 
    private static final SecureRandom RANDOM = new SecureRandom();
 
    // ---------------- Console input readers (validate before reaching the database) ----------------
 
    // Reads an integer, re-prompting on invalid input instead of crashing the program.
    public static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }
 
    // Reads a monetary amount as BigDecimal, re-prompting on invalid input.
    public static BigDecimal readAmount(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return new BigDecimal(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid amount (e.g. 100 or 99.50).");
            }
        }
    }
 
    // Reads a line of text, re-prompting if left blank (handles multi-word input like full names).
    public static String readNonEmptyLine(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("This field cannot be empty.");
        }
    }
 
    // Reads and validates an email address, re-prompting until it's a valid .com address.
    public static String readEmail(Scanner sc, String prompt) {
        while (true) {
            String email = readNonEmptyLine(sc, prompt);
            if (isValidEmail(email)) {
                return email;
            }
            System.out.println("Please enter a valid email address ending in .com (e.g. name@example.com).");
        }
    }
 
    // Reads and validates a phone number, re-prompting until it's exactly 10 digits.
    public static String readPhone(Scanner sc, String prompt) {
        while (true) {
            String phone = readNonEmptyLine(sc, prompt);
            if (isValidPhone(phone)) {
                return phone;
            }
            System.out.println("Phone number should be 10 digits.");
        }
    }
 
    // Reads an account type, restricting input to SAVINGS or CURRENT, re-prompting otherwise.
    public static String readAccountType(Scanner sc, String prompt) {
        while (true) {
            String type = readNonEmptyLine(sc, prompt).toUpperCase();
            if (isValidAccountType(type)) {
                return type;
            }
            System.out.println("Account type must be either SAVINGS or CURRENT.");
        }
    }
 
    // Reads a positive amount only (used for deposits, withdrawals, transfers).
    public static BigDecimal readPositiveAmount(Scanner sc, String prompt) {
        while (true) {
            BigDecimal amount = readAmount(sc, prompt);
            if (isPositiveAmount(amount)) {
                return amount;
            }
            System.out.println("Amount must be greater than zero.");
        }
    }
 
    // ---------------- Plain validation checks (reusable without console prompting) ----------------
 
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }
 
    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone).matches();
    }
 
    public static boolean isValidAccountType(String type) {
        return "SAVINGS".equals(type) || "CURRENT".equals(type);
    }
 
    public static boolean isPositiveAmount(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) > 0;
    }
 
    public static boolean isNonNegativeAmount(BigDecimal amount) {
        return amount != null && amount.compareTo(BigDecimal.ZERO) >= 0;
    }
 
    // ---------------- Account number generation ----------------
 
    // Generates a random 12-digit account number, e.g. "AC" + 10 random digits.
    // Uniqueness against the database is the caller's responsibility (see
    // BankingManagementSystem.generateUniqueAccountNumber, which retries on collision).
    public static String generateAccountNumber() {
        StringBuilder sb = new StringBuilder("AC");
        for (int i = 0; i < 10; i++) {
            sb.append(RANDOM.nextInt(10)); // one random digit 0-9
        }
        return sb.toString();
    }
}