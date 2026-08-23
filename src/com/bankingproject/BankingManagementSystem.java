package com.bankingproject;
 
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
 
            System.out.print("Enter the choice : ");
            int choice = sc.nextInt();
 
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
 
        System.out.print("Enter customer name: ");
        String name = sc.next();
 
        System.out.print("Enter email: ");
        String email = sc.next();
 
        System.out.print("Enter phone: ");
        String phone = sc.next();
 
        String sql = "INSERT INTO customers(customer_name, email, phone) VALUES (?, ?, ?)";
 
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
 
            ps.setString(1, name);
            ps.setString(2, email);
            ps.setString(3, phone);
 
            ps.executeUpdate();
            System.out.println("Customer added successfully....");
 
        } catch (SQLException e) {
            System.out.println("Error adding customer: " + e.getMessage());
        }
    }
 
    // ---------------- 1. Account Creation ----------------
    static void accountCreation() {
 
        System.out.print("Enter Customer ID: ");
        int customerId = sc.nextInt();
 
        System.out.print("Enter account number: ");
        String accountNumber = sc.next();
 
        System.out.print("Enter account type (SAVINGS/CURRENT): ");
        String accountType = sc.next();
 
        System.out.print("Enter initial deposit amount: ");
        double initialBalance = sc.nextDouble();
 
        if (initialBalance < 0) {
            System.out.println("Initial balance cannot be negative.");
            return;
        }
 
        String sql =
                "INSERT INTO accounts(customer_id, account_number, account_type, balance) " +
                "VALUES (?, ?, ?, ?)";
 
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
 
            ps.setInt(1, customerId);
            ps.setString(2, accountNumber);
            ps.setString(3, accountType);
            ps.setDouble(4, initialBalance);
 
            ps.executeUpdate();
            System.out.println("Account created successfully....");
 
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Account creation failed: customer ID invalid or account number already exists.");
        } catch (SQLException e) {
            System.out.println("Database error while creating account: " + e.getMessage());
        }
    }
 
    // ---------------- 2. Deposit (Transaction) ----------------
    static void deposit() {
 
        System.out.print("Enter Account ID: ");
        int accountId = sc.nextInt();
 
        System.out.print("Enter deposit amount: ");
        double amount = sc.nextDouble();
 
        if (amount <= 0) {
            System.out.println("Deposit amount must be positive.");
            return;
        }
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);
 
            // Update balance
            String updateSQL = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
            double newBalance;
 
            try (PreparedStatement ps = con.prepareStatement(updateSQL)) {
                ps.setDouble(1, amount);
                ps.setInt(2, accountId);
 
                int rows = ps.executeUpdate();
 
                if (rows == 0) {
                    System.out.println("Account not found.");
                    con.rollback();
                    return;
                }
            }
 
            // Fetch new balance
            String balanceSQL = "SELECT balance FROM accounts WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(balanceSQL)) {
                ps.setInt(1, accountId);
                ResultSet rs = ps.executeQuery();
                rs.next();
                newBalance = rs.getDouble("balance");
            }
 
            // Log transaction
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
 
        System.out.print("Enter Account ID: ");
        int accountId = sc.nextInt();
 
        System.out.print("Enter withdrawal amount: ");
        double amount = sc.nextDouble();
 
        if (amount <= 0) {
            System.out.println("Withdrawal amount must be positive.");
            return;
        }
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);
 
            // Check sufficient balance
            double currentBalance = getBalanceForUpdate(con, accountId);
 
            if (currentBalance < 0) {
                System.out.println("Account not found.");
                con.rollback();
                return;
            }
 
            if (currentBalance < amount) {
                System.out.println("Insufficient balance. Available: " + currentBalance);
                con.rollback();
                return;
            }
 
            // Deduct balance
            String updateSQL = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateSQL)) {
                ps.setDouble(1, amount);
                ps.setInt(2, accountId);
                ps.executeUpdate();
            }
 
            double newBalance = currentBalance - amount;
 
            // Log transaction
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
 
        System.out.print("Enter Source Account ID: ");
        int fromAccountId = sc.nextInt();
 
        System.out.print("Enter Destination Account ID: ");
        int toAccountId = sc.nextInt();
 
        if (fromAccountId == toAccountId) {
            System.out.println("Source and destination accounts cannot be the same.");
            return;
        }
 
        System.out.print("Enter transfer amount: ");
        double amount = sc.nextDouble();
 
        if (amount <= 0) {
            System.out.println("Transfer amount must be positive.");
            return;
        }
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);   // Nothing is committed until every step succeeds
 
            // --- Step 1: Validate source account and balance ---
            double sourceBalance = getBalanceForUpdate(con, fromAccountId);
 
            if (sourceBalance < 0) {
                System.out.println("Source account not found.");
                con.rollback();
                return;
            }
 
            if (sourceBalance < amount) {
                System.out.println("Insufficient balance. Transfer aborted, no money deducted.");
                con.rollback();
                return;
            }
 
            // --- Step 2: Validate destination account exists ---
            double destBalance = getBalanceForUpdate(con, toAccountId);
 
            if (destBalance < 0) {
                System.out.println("Destination account not found. Transfer aborted, no money deducted.");
                con.rollback();
                return;
            }
 
            // --- Step 3: Deduct from source ---
            String debitSQL = "UPDATE accounts SET balance = balance - ? WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(debitSQL)) {
                ps.setDouble(1, amount);
                ps.setInt(2, fromAccountId);
                ps.executeUpdate();
            }
 
            // --- Step 4: Credit destination ---
            String creditSQL = "UPDATE accounts SET balance = balance + ? WHERE account_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(creditSQL)) {
                ps.setDouble(1, amount);
                ps.setInt(2, toAccountId);
                ps.executeUpdate();
            }
 
            // If anything above throws, we jump straight to catch -> rollback,
            // so the debit in Step 3 is undone along with everything else.
 
            double newSourceBalance = sourceBalance - amount;
            double newDestBalance = destBalance + amount;
 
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
 
        System.out.print("Enter Account ID: ");
        int accountId = sc.nextInt();
 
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
                System.out.printf("%-6d %-15s %-10.2f %-12.2f %-25s %-20s%n",
                        rs.getInt("transaction_id"),
                        rs.getString("transaction_type"),
                        rs.getDouble("amount"),
                        rs.getDouble("balance_after"),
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
 
    // ---------------- Helper: fetch balance, -1 if account doesn't exist ----------------
    static double getBalanceForUpdate(Connection con, int accountId) throws SQLException {
 
        String sql = "SELECT balance FROM accounts WHERE account_id = ?";
 
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ResultSet rs = ps.executeQuery();
 
            if (rs.next()) {
                return rs.getDouble("balance");
            }
            return -1;
        }
    }
 
    // ---------------- Helper: insert a row into transactions ----------------
    static void logTransaction(Connection con, int accountId, String type,
                                double amount, double balanceAfter, String description) throws SQLException {
 
        String sql =
                "INSERT INTO transactions(account_id, transaction_type, amount, balance_after, description) " +
                "VALUES (?, ?, ?, ?, ?)";
 
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, type);
            ps.setDouble(3, amount);
            ps.setDouble(4, balanceAfter);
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
 