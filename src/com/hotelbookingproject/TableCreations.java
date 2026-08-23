package com.hotelbookingproject;
 
import java.sql.*;
 
public class TableCreations {
 
    public static void createTables() {
 
        try
            ( Connection con = DBConnection.getConnection();
              Statement stm = con.createStatement())
        {
            String rooms = """
                    create table if not exists rooms (
                    room_id INT PRIMARY KEY AUTO_INCREMENT,
                    room_number VARCHAR(10) UNIQUE NOT NULL,
                    room_type VARCHAR(30),
                    price_per_night DECIMAL(10,2) NOT NULL,
                    status VARCHAR(20) DEFAULT 'AVAILABLE'
                    )
                    """;
 
            String customers = """
                    create table if not exists customers (
                    customer_id INT PRIMARY KEY AUTO_INCREMENT,
                    customer_name VARCHAR(100) NOT NULL,
                    email VARCHAR(100) UNIQUE NOT NULL,
                    phone VARCHAR(15)
                    )
                    """;
 
            String bookings = """
                    create table if not exists bookings (
                    booking_id INT PRIMARY KEY AUTO_INCREMENT,
                    customer_id INT NOT NULL,
                    room_id INT NOT NULL,
                    check_in_date DATE NOT NULL,
                    check_out_date DATE NOT NULL,
                    actual_check_in TIMESTAMP NULL,
                    actual_check_out TIMESTAMP NULL,
                    total_amount DECIMAL(10,2),
                    status VARCHAR(20) DEFAULT 'BOOKED',
                    FOREIGN KEY(customer_id) REFERENCES customers(customer_id),
                    FOREIGN KEY(room_id) REFERENCES rooms(room_id)
                    )
                    """;
 
            stm.executeUpdate(rooms);
            stm.executeUpdate(customers);
            stm.executeUpdate(bookings);
 
            System.out.println("All tables created successfully.");
 
        }
        catch(Exception e) {
            e.printStackTrace();
        }
    }
}
 