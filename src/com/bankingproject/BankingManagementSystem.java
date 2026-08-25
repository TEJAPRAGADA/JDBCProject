package com.bankingproject;
 
import java.math.BigDecimal;
import java.sql.*;
import java.util.Scanner;
 
public class BankingManagementSystem {
 
    static Scanner sc = new Scanner(System.in);
 
    public static void main(String[] args) {
 
        TableCreations.createTables();
 
        while (true) {
            System.out.println("\n ----BANKING MANAGEMENT SYSTEM----");
            System.out.println("1. Add Customer");
            System.out.println("2. Account Creation");
            System.out.println("3. Deposit");
            System.out.println("4. Withdrawal");
            System.out.println("5. Fund Transfer");
            System.out.println("6. Transaction History");
            System.out.println("7. Exit");
 
            int choice = Validations.readInt(sc, "Enter the choice : ");
 
            switch (choice) {
                case 1: addCustomer(); break;
                case 2: accountCreation(); break;
                case 3: deposit(); break;
                case 4: withdrawal(); break;
                case 5: fundTransfer(); break;
                case 6: transactionHistory(); break;
                case 7:
                    System.out.println("Thank you for using Banking Management System!");
                    System.exit(0);
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
 
    // ---------------- Add Customer (setup helper) ----------------
    static void addCustomer() {
 
        String name = Validations.readNonEmptyLine(sc, "Enter customer name: ");
        String email = Validations.readEmail(sc, "Enter email: ");
        String phone = Validations.readPhone(sc, "Enter phone: ");
 
        String sql = "INSERT INTO customers(customer_name, email, phone) VALUES (?, ?, ?)";
 
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
 
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);
 
            ps.executeUpdate();
            System.out.println("Customer added successfully....");
 
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Could not add customer: email already in use.");
        } catch (SQLException e) {
            System.out.println("Error adding customer: " + e.getMessage());
        }
    }
 
    // ---------------- 1. Account Creation ----------------
    static void accountCreation() {
 
        int customerId = Validations.readInt(sc, "Enter Customer ID: ");
        String accountType = Validations.readAccountType(sc, "Enter account type (SAVINGS/CURRENT): ");
        BigDecimal initialBalance = Validations.readAmount(sc, "Enter initial deposit amount: ");
 
        if (!Validations.isNonNegativeAmount(initialBalance)) {
            System.out.println("Initial balance cannot be negative.");
            return;
        }
 
        try (Connection con = DBConnection.getConnection()) {
 
            // Pre-check: does the customer actually exist?
            if (!customerExists(con, customerId)) {
                System.out.println("Account creation failed: no customer with ID " + customerId + ".");
                return;
            }
 
            // Generate a random account number, retrying on the rare chance of a collision.
            String accountNumber = generateUniqueAccountNumber(con);
 
            String sql =
                    "INSERT INTO accounts(customer_id, account_number, account_type, balance) " +
                    "VALUES (?, ?, ?, ?)";
 
            try (PreparedStatement ps = con.prepareStatement(sql)) {
 
                ps.setInt(1, customerId);
                ps.setString(2, accountNumber);
                ps.setString(3, accountType);
                ps.setBigDecimal(4, initialBalance);
 
                ps.executeUpdate();
                System.out.println("Account created successfully. Account number: " + accountNumber);
            }
 
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Account creation failed: account number already exists.");
        } catch (SQLException e) {
            System.out.println("Database error while creating account: " + e.getMessage());
        }
    }
 
    // ---------------- 2. Deposit (Transaction) ----------------
    static void deposit() {
 
        int accountId = Validations.readInt(sc, "Enter Account ID: ");
        BigDecimal amount = Validations.readPositiveAmount(sc, "Enter deposit amount: ");
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);
 
            String updateSQL = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateSQL)) {
                ps.setBigDecimal(1, amount);
                ps.setInt(2, accountId);
 
                int rows = ps.executeUpdate();
 
                if (rows == 0) {
                    System.out.println("Account not found.");
                    con.rollback();
                    return;
                }
            }
 
            BigDecimal newBalance = getBalanceForUpdate(con, accountId);
 
            logTransaction(con, accountId, "DEPOSIT", amount, newBalance, "Cash deposit");
 
            con.commit();
 
            System.out.println("Deposit successful. New balance: " + newBalance);
 
        } catch (SQLException e) {
            rollbackSafely(con);
            System.out.println("Deposit failed due to a database error: " + e.getMessage());
 
        } finally {
            closeSafely(con);
        }
    }
 
    // ---------------- 3. Withdrawal (Transaction) ----------------
    static void withdrawal() {
 
        int accountId = Validations.readInt(sc, "Enter Account ID: ");
        BigDecimal amount = Validations.readPositiveAmount(sc, "Enter withdrawal amount: ");
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);
 
            BigDecimal currentBalance = getBalanceForUpdate(con, accountId);
 
            if (currentBalance == null) {
                System.out.println("Account not found.");
                con.rollback();
                return;
            }
 
            if (currentBalance.compareTo(amount) < 0) {
                System.out.println("Insufficient balance. Available: " + currentBalance);
                con.rollback();
                return;
            }
 
            String updateSQL = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateSQL)) {
                ps.setBigDecimal(1, amount);
                ps.setInt(2, accountId);
                ps.executeUpdate();
            }
 
            BigDecimal newBalance = currentBalance.subtract(amount);
 
            logTransaction(con, accountId, "WITHDRAWAL", amount, newBalance, "Cash withdrawal");
 
            con.commit();
 
            System.out.println("Withdrawal successful. New balance: " + newBalance);
 
        } catch (SQLException e) {
            rollbackSafely(con);
            System.out.println("Withdrawal failed due to a database error: " + e.getMessage());
 
        } finally {
            closeSafely(con);
        }
    }
 
    // ---------------- 4. Fund Transfer (Transaction, no deduction if transfer fails) ----------------
    static void fundTransfer() {
 
        int fromAccountId = Validations.readInt(sc, "Enter Source Account ID: ");
        int toAccountId = Validations.readInt(sc, "Enter Destination Account ID: ");
 
        if (fromAccountId == toAccountId) {
            System.out.println("Source and destination accounts cannot be the same.");
            return;
        }
 
        BigDecimal amount = Validations.readPositiveAmount(sc, "Enter transfer amount: ");
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);   // Nothing is committed until every step succeeds
 
            // --- Step 1: Validate source account and balance (locks the row) ---
            BigDecimal sourceBalance = getBalanceForUpdate(con, fromAccountId);
 
            if (sourceBalance == null) {
                System.out.println("Source account not found.");
                con.rollback();
                return;
            }
 
            if (sourceBalance.compareTo(amount) < 0) {
                System.out.println("Insufficient balance. Transfer aborted, no money deducted.");
                con.rollback();
                return;
            }
 
            // --- Step 2: Validate destination account exists (locks the row) ---
            BigDecimal destBalance = getBalanceForUpdate(con, toAccountId);
 
            if (destBalance == null) {
                System.out.println("Destination account not found. Transfer aborted, no money deducted.");
                con.rollback();
                return;
            }
 
            // --- Step 3: Deduct from source ---
            String debitSQL = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(debitSQL)) {
                ps.setBigDecimal(1, amount);
                ps.setInt(2, fromAccountId);
                ps.executeUpdate();
            }
 
            // --- Step 4: Credit destination ---
            String creditSQL = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(creditSQL)) {
                ps.setBigDecimal(1, amount);
                ps.setInt(2, toAccountId);
                ps.executeUpdate();
            }
 
            // If anything above throws, we jump straight to catch -> rollback,
            // so the debit in Step 3 is undone along with everything else.
 
            BigDecimal newSourceBalance = sourceBalance.subtract(amount);
            BigDecimal newDestBalance = destBalance.add(amount);
 
            // --- Step 5: Log both sides of the transfer ---
            logTransaction(con, fromAccountId, "TRANSFER_OUT", amount, newSourceBalance,
                    "Transfer to account " + toAccountId);
 
            logTransaction(con, toAccountId, "TRANSFER_IN", amount, newDestBalance,
                    "Transfer from account " + fromAccountId);
 
            // --- Step 6: Only now commit — this is the single point of no return ---
            con.commit();
 
            System.out.println("\nFund transfer successful!");
            System.out.println("From Account " + fromAccountId + " new balance: " + newSourceBalance);
            System.out.println("To Account   " + toAccountId + " new balance: " + newDestBalance);
 
        } catch (SQLException e) {
            // Any failure at any step (constraint violation, connection drop, etc.)
            // rolls back the ENTIRE transaction, so the source account is never
            // left debited without the destination being credited.
            rollbackSafely(con);
            System.out.println("Transfer failed. No money was deducted. Reason: " + e.getMessage());
 
        } finally {
            closeSafely(con);
        }
    }
 
    // ---------------- 5. Transaction History ----------------
    static void transactionHistory() {
 
        int accountId = Validations.readInt(sc, "Enter Account ID: ");
 
        String sql =
                "SELECT transaction_id, transaction_type, amount, balance_after, description, transaction_date " +
                "FROM transactions WHERE account_id = ? ORDER BY transaction_date DESC";
 
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
 
            ps.setInt(1, accountId);
            ResultSet rs = ps.executeQuery();
 
            System.out.println("\n------------- TRANSACTION HISTORY -------------");
            System.out.printf("%-6s %-15s %-10s %-12s %-25s %-20s%n",
                    "ID", "Type", "Amount", "Balance", "Description", "Date");
            System.out.println("--------------------------------------------------------------------------------------");
 
            boolean found = false;
 
            while (rs.next()) {
                found = true;
                System.out.printf("%-6d %-15s %-10s %-12s %-25s %-20s%n",
                        rs.getInt("transaction_id"),
                        rs.getString("transaction_type"),
                        rs.getBigDecimal("amount"),
                        rs.getBigDecimal("balance_after"),
                        rs.getString("description"),
                        rs.getTimestamp("transaction_date"));
            }
 
            if (!found) {
                System.out.println("No transactions found for this account.");
            }
 
        } catch (SQLException e) {
            System.out.println("Error fetching transaction history: " + e.getMessage());
        }
    }
 
    // ---------------- Helper: generate a random account number guaranteed unique in the DB ----------------
    static String generateUniqueAccountNumber(Connection con) throws SQLException {
 
        String sql = "SELECT 1 FROM accounts WHERE account_number = ?";
 
        while (true) {
            String candidate = Validations.generateAccountNumber();
 
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return candidate; // no existing row matched — safe to use
                    }
                    // Extremely unlikely collision (1 in 10 billion) — loop and try again.
                }
            }
        }
    }
 
    // ---------------- Helper: does this customer exist? ----------------
    static boolean customerExists(Connection con, int customerId) throws SQLException {
 
        String sql = "SELECT 1 FROM customers WHERE customer_id = ?";
 
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
 
    // ---------------- Helper: fetch balance, locking the row; null if account doesn't exist ----------------
    static BigDecimal getBalanceForUpdate(Connection con, int accountId) throws SQLException {
 
        // FOR UPDATE locks the matching row until the current transaction commits/rolls back,
        // preventing a second concurrent deposit/withdrawal/transfer on the same account
        // from reading a stale balance in between.
        String sql = "SELECT balance FROM accounts WHERE account_id = ? FOR UPDATE";
 
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getBigDecimal("balance");
                }
                return null;
            }
        }
    }
 
    // ---------------- Helper: insert a row into transactions ----------------
    static void logTransaction(Connection con, int accountId, String type,
                                BigDecimal amount, BigDecimal balanceAfter, String description) throws SQLException {
 
        String sql =
                "INSERT INTO transactions(account_id, transaction_type, amount, balance_after, description) " +
                "VALUES (?, ?, ?, ?, ?)";
 
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, type);
            ps.setBigDecimal(3, amount);
            ps.setBigDecimal(4, balanceAfter);
            ps.setString(5, description);
            ps.executeUpdate();
        }
    }
 
    // ---------------- Helper: safe rollback ----------------
    static void rollbackSafely(Connection con) {
        try {
            if (con != null) {
                con.rollback();
                System.out.println("Transaction rolled back. Database left unchanged.");
            }
        } catch (SQLException ex) {
            System.out.println("Rollback failed: " + ex.getMessage());
        }
    }
 
    // ---------------- Helper: safe close ----------------
    static void closeSafely(Connection con) {
        try {
            if (con != null) {
                con.setAutoCommit(true);
                con.close();
            }
        } catch (SQLException e) {
            System.out.println("Error closing connection: " + e.getMessage());
        }
    }
}