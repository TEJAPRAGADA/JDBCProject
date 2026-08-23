package com.bankingproject;
 
import java.sql.*;
 
public class TableCreations {
 
    public static void createTables() {
 
        try
            ( Connection con = DBConnection.getConnection();
              Statement stm = con.createStatement())
        {
            String customers = """
                    create table if not exists customers (
                    customer_id INT PRIMARY KEY AUTO_INCREMENT,
                    customer_name VARCHAR(100) NOT NULL,
                    email VARCHAR(100) UNIQUE NOT NULL,
                    phone VARCHAR(15)
                    )
                    """;
 
            String accounts = """
                    create table if not exists accounts (
                    account_id INT PRIMARY KEY AUTO_INCREMENT,
                    customer_id INT NOT NULL,
                    account_number VARCHAR(20) UNIQUE NOT NULL,
                    account_type VARCHAR(20) DEFAULT 'SAVINGS',
                    balance DECIMAL(12,2) NOT NULL DEFAULT 0,
                    FOREIGN KEY(customer_id) REFERENCES customers(customer_id)
                    )
                    """;
 
            String transactions = """
                    create table if not exists transactions (
                    transaction_id INT PRIMARY KEY AUTO_INCREMENT,
                    account_id INT NOT NULL,
                    transaction_type VARCHAR(20) NOT NULL,
                    amount DECIMAL(12,2) NOT NULL,
                    balance_after DECIMAL(12,2) NOT NULL,
                    description VARCHAR(150),
                    transaction_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY(account_id) REFERENCES accounts(account_id)
                    )
                    """;
 
            stm.executeUpdate(customers);
            stm.executeUpdate(accounts);
            stm.executeUpdate(transactions);
 
            System.out.println("All tables created successfully.");
 
        }
        catch(Exception e) {
            e.printStackTrace();
        }
    }
}
 