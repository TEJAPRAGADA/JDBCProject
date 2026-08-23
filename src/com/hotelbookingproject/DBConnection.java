package com.hotelbookingproject;
 
import java.sql.*;
 
public class DBConnection {
 
    private static final String url =
            "jdbc:mysql://localhost:3306/hotel_db";
    private static final String user = "root";
    private static final String password = "Teja2001";
 
    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new RuntimeException("MySQL JDBC Driver not found on classpath.", e);
        }
        return DriverManager.getConnection(url, user, password);
    }
}
 