package com.ecommerceproject;

import java.sql.*;

public class DBConnection {

	
	private static final String url =
            "jdbc:mysql://localhost:3306/ecommerce_db";
    private static final String user = "root";
    private static final String password = "Teja2001"; 

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
   }
}