package com.ecommerceproject;

import java.sql.*;

public class TableCreations {
	
	public static void createTables() {
		
		try
		    ( Connection con=DBConnection.getConnection();
			  Statement stm=con.createStatement())
		{
			String products ="""
					create table if not exists products (
					product_id INT PRIMARY KEY AUTO_INCREMENT,
					product_name VARCHAR(100) NOT NULL,
					category VARCHAR(50),
					price DECIMAL(10,2) NOT NULL,
					stock INT NOT NULL
					)
					""";
			
			String customers ="""    
					create table if not exists customers (
					customer_id INT PRIMARY KEY AUTO_INCREMENT,
					customer_name VARCHAR(100) NOT NULL,
					email VARCHAR(100) UNIQUE NOT NULL,
					phone VARCHAR(15)
					)
					""";
			String orders = """
					create table if not exists orders (
					order_id INT PRIMARY KEY AUTO_INCREMENT,
					customer_id INT NOT NULL,
					order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
					total_amount DECIMAL(10,2),
					status VARCHAR(30) DEFAULT 'PLACED',
					FOREIGN KEY(customer_id) REFERENCES customers(customer_id)
					)
					""" ;
			String orderItems = """
					create table if not exists order_items (
					order_item_id INT PRIMARY KEY AUTO_INCREMENT,
					order_id INT NOT NULL,
					product_id INT NOT NULL,
					quantity INT NOT NULL,
					price DECIMAL(10,2) NOT NULL,
					FOREIGN KEY(order_id) REFERENCES orders(order_id),
					FOREIGN KEY(product_id) REFERENCES products(product_id)
					)
					""";
			

            stm.executeUpdate(products);
            stm.executeUpdate(customers);
            stm.executeUpdate(orders);
            stm.executeUpdate(orderItems);

            System.out.println("All tables created successfully.");
			
		}
		catch(Exception e) {
			e.printStackTrace();
		}
		
		
	}
	

}