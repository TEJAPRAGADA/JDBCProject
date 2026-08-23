package com.ecommerceproject;

import java.sql.*;
import java.util.*;

public class EcommerceProduct {
	
	 static Scanner sc = new Scanner(System.in);
	 
	 static Map<Integer, Integer> cart = new LinkedHashMap<>();

	public static void main(String[] args) {
		
		 TableCreations.createTables();
		 
		 while(true) {
			 System.out.println("\n ----E-COMMERCE PRODUCT MANAGEMENT----");
			 System.out.println("1. Product Catalog");
			 System.out.println("2. Add Product");
	         System.out.println("3. Add Customer");
	         System.out.println("4. Shopping Cart");
	         System.out.println("5. Place Order");
	         System.out.println("6. Order Tracking");
	         System.out.println("7. Exit");
	         
	         System.out.println("Enter the choice : ");
	         int choice=sc.nextInt();
	         
	         switch(choice) {
	         
	                 case 1:
	                	         productCatalog();
	                               break;
	                 case 2:
	                	         addProduct();
	                	               break;
	                 case 3:
	                	         addCustomer();
	                	               break;
	                 case 4:
	                         shoppingCart();
	                               break;
	                 case 5:
	                         placeOrder();
	                               break;

	                 case 6:
	                         orderTracking();
	                               break;

	                 case 7:
	                     System.out.println("Thank you for using E-Commerce System!");
	                     System.exit(0);
	                     break;

	                 default:
	                     System.out.println("Invalid choice!");
	         
	         }
		 }
	 }

// 1.Product catalog
	static void productCatalog() {
		
		String sql="select * from products";
		
		try(Connection con =DBConnection.getConnection();
				PreparedStatement ps=con.prepareStatement(sql);
				ResultSet rs=ps.executeQuery())
		{
			System.out.println("\n-----PRODUCT CATALOG -----");
			
			System.out.printf("%-5s %-20s %-15s %-10s %-10s%n",
					"ID", "Product", "Category", "Price", "Stock");
			
			System.out.println("---------------------------------------------------");
			
			while(rs.next()) {
				
				System.out.printf("%-5d %-20s %-15s %-10.2f %-10d%n",
						rs.getInt("product_id"),
					    rs.getString("product_name"),
					    rs.getString("category"),
					    rs.getDouble("price"),
					    rs.getInt("stock"));
			}
		}
		catch(Exception e) {
			e.printStackTrace();
		}
	}
	
// 2.Add Product
	static void addProduct() {
		
		    System.out.print("Enter product name: ");
	        String name = sc.next();

	        System.out.print("Enter category: ");
	        String category = sc.next();

	        System.out.print("Enter price: ");
	        double price = sc.nextDouble();

	        System.out.print("Enter stock: ");
	        int stock = sc.nextInt();
	        
	        String sql =
	                "insert into products(product_name, category, price, stock) values (?, ?, ?, ?)";
	        
	        try(Connection con = DBConnection.getConnection();
	        		PreparedStatement ps = con.prepareStatement(sql))
	        {

	            ps.setString(1, name);
	            ps.setString(2, category);
	            ps.setDouble(3, price);
	            ps.setInt(4, stock);

	            int result = ps.executeUpdate();

	            if (result > 0) {
	                System.out.println("Product added successfully....");
	            }
	        }
	        catch(Exception e) {
	        	      e.printStackTrace();
	        }
	}

// 3.Add Customer
	static void addCustomer() {
		
		 System.out.print("Enter customer name: ");
	        String name = sc.next();

	        System.out.print("Enter email: ");
	        String email = sc.next();

	        System.out.print("Enter phone: ");
	        String phone = sc.next();

	        String sql =
	                "INSERT INTO customers(customer_name, email, phone) VALUES (?, ?, ?)";
	
	    try(Connection con=DBConnection.getConnection();
	    		PreparedStatement ps=con.prepareStatement(sql))
	    {
	    	        ps.setString(1, name);
	            ps.setString(2, email);
	            ps.setString(3, phone);

	            ps.executeUpdate();

	            System.out.println("Customer Details added successfully....");
	    }
	    catch(Exception e) {
	    	
	    	     e.printStackTrace();
	    }
	
	}
	
// 4.Shopping cart
	static void shoppingCart() {
		
		 while (true) {

	            System.out.println("\n----------- SHOPPING CART -----------");
	            System.out.println("1. Add Product to Cart");
	            System.out.println("2. View Cart");
	            System.out.println("3. Remove Product");
	            System.out.println("4. Clear Cart");
	            System.out.println("5. Back");

	            System.out.print("Enter choice: ");
	            int choice = sc.nextInt();

	            switch (choice) {

	                case 1:
	                    addToCart();
	                    break;

	                case 2:
	                    viewCart();
	                    break;

	                case 3:
	                    removeFromCart();
	                    break;
	                case 4:
	                    cart.clear();
	                    System.out.println("Cart cleared.....");
	                    break;

	                case 5:
	                    return;

	                default:
	                    System.out.println("Invalid choice......");
	            }
	        }
	    }
	
	// sub 1.Added to cart
	 static void addToCart() {

	        productCatalog();

	        System.out.print("\nEnter product ID: ");
	        int productId = sc.nextInt();

	        System.out.print("Enter quantity: ");
	        int quantity = sc.nextInt();

	        String sql =
	                "SELECT product_name, stock FROM products WHERE product_id = ?";

	        try (Connection con = DBConnection.getConnection();
	             PreparedStatement ps = con.prepareStatement(sql)) {

	            ps.setInt(1, productId);

	            ResultSet rs = ps.executeQuery();
	            
	            if (rs.next()) {

	                int stock = rs.getInt("stock");

	                if (quantity <= stock) {

	                    cart.put(productId,
	                            cart.getOrDefault(productId, 0) + quantity);

	                    System.out.println(
	                            rs.getString("product_name") +
	                            " added to cart.");

	                } else {

	                    System.out.println("Insufficient stock.");
	                }

	            } else {

	                System.out.println("Product not found.");
	            }

	        } catch (Exception e) {
	            e.printStackTrace();
	        }
	    }
	 
	 // sub 2.View Cart
	 static void viewCart() {

	        if (cart.isEmpty()) {
	            System.out.println("Cart is empty.");
	            return;
	        }

	        String sql =
	                "SELECT product_id, product_name, price " +
	                "FROM products WHERE product_id = ?";

	        double total = 0;

	        System.out.println("\n---------------- CART ----------------");

	        try (Connection con = DBConnection.getConnection()) {

	            for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {

	                int productId = entry.getKey();
	                int quantity = entry.getValue();

	                try (PreparedStatement ps =
	                             con.prepareStatement(sql)) {

	                    ps.setInt(1, productId);
	                    ResultSet rs = ps.executeQuery();

	                    if (rs.next()) {

	                        double price = rs.getDouble("price");
	                        double amount = price * quantity;

	                        System.out.println(
	                                "Product: " +
	                                rs.getString("product_name"));

	                        System.out.println(
	                                "Price: " + price);

	                        System.out.println(
	                                "Quantity: " + quantity);

	                        System.out.println(
	                                "Amount: " + amount);

	                        System.out.println("--------------------------------");

	                        total += amount;
	                    }
	                }
	            }
	            System.out.println("TOTAL AMOUNT = " + total);

	        } catch (Exception e) {
	            e.printStackTrace();
	        }
	    }
	 
	 // sub 3.Remove
	 static void removeFromCart() {

	        if (cart.isEmpty()) {

	            System.out.println("Cart is empty.");
	            return;
	        }

	        viewCart();

	        System.out.print("Enter product ID to remove: ");
	        int productId = sc.nextInt();

	        if (cart.containsKey(productId)) {

	            cart.remove(productId);

	            System.out.println("Product removed from cart.");

	        } else {

	            System.out.println("Product not found in cart.");
	        }
	    }
	 
//5.place order
	 static void placeOrder() {

	        if (cart.isEmpty()) {

	            System.out.println("Cart is empty. Add products first.");
	            return;
	        }

	        System.out.print("Enter customer ID: ");
	        int customerId = sc.nextInt();

	        Connection con = null;
	        try {

	            con = DBConnection.getConnection();

	            // Start transaction
	            con.setAutoCommit(false);

	            // Check customer
	            String customerSQL =
	                    "SELECT customer_id FROM customers " +
	                    "WHERE customer_id = ?";

	            try (PreparedStatement ps =
	                         con.prepareStatement(customerSQL)) {

	                ps.setInt(1, customerId);

	                ResultSet rs = ps.executeQuery();

	                if (!rs.next()) {

	                    System.out.println("Customer not found.");
	                    con.rollback();
	                    return;
	                }
	            }
	            
	            double total = 0;

	            // Calculate total
	            String productSQL =
	                    "SELECT price, stock FROM products " +
	                    "WHERE product_id = ?";

	            for (Map.Entry<Integer, Integer> entry :
	                    cart.entrySet()) {

	                int productId = entry.getKey();
	                int quantity = entry.getValue();

	                try (PreparedStatement ps =
	                             con.prepareStatement(productSQL)) {

	                    ps.setInt(1, productId);

	                    ResultSet rs = ps.executeQuery();

	                    if (!rs.next()) {

	                        System.out.println("Product not found.");
	                        con.rollback();
	                        return;
	                    }
	                    double price = rs.getDouble("price");
	                    int stock = rs.getInt("stock");

	                    if (quantity > stock) {

	                        System.out.println(
	                                "Insufficient stock for product ID "
	                                + productId);

	                        con.rollback();
	                        return;
	                    }

	                    total += price * quantity;
	                }
	            }
	            
	     // Insert order
	            String orderSQL =
	                    "INSERT INTO orders(customer_id, total_amount, status) " +
	                    "VALUES (?, ?, 'PLACED')";

	            int orderId;

	            try (PreparedStatement ps =
	                         con.prepareStatement(
	                                 orderSQL,
	                                 Statement.RETURN_GENERATED_KEYS)) {

	                ps.setInt(1, customerId);
	                ps.setDouble(2, total);

	                ps.executeUpdate();

	                ResultSet keys = ps.getGeneratedKeys();

	                keys.next();

	                orderId = keys.getInt(1);
	            }
	          
	     // Batch insert order items
	            
	            String itemSQL =
	                    "INSERT INTO order_items " +
	                    "(order_id, product_id, quantity, price) " +
	                    "VALUES (?, ?, ?, ?)";

	            try (PreparedStatement ps =
	                         con.prepareStatement(itemSQL)) {

	                for (Map.Entry<Integer, Integer> entry :
	                        cart.entrySet()) {

	                    int productId = entry.getKey();
	                    int quantity = entry.getValue();

	                    double price = 0;

	                    String priceSQL =
	                            "SELECT price FROM products " +
	                            "WHERE product_id = ?";

	                    try (PreparedStatement pricePS =
	                                 con.prepareStatement(priceSQL)) {

	                        pricePS.setInt(1, productId);

	                        ResultSet rs = pricePS.executeQuery();

	                        if (rs.next()) {
	                            price = rs.getDouble("price");
	                        }
	                    }

	                    ps.setInt(1, orderId);
	                    ps.setInt(2, productId);
	                    ps.setInt(3, quantity);
	                    ps.setDouble(4, price);

	                    
	                    ps.addBatch();
	                }

	                ps.executeBatch();
	            }
	        
	    // Update stock 
	            
	            String stockSQL =
	                    "UPDATE products " +
	                    "SET stock = stock - ? " +
	                    "WHERE product_id = ?";

	            try (PreparedStatement ps =
	                         con.prepareStatement(stockSQL)) {

	                for (Map.Entry<Integer, Integer> entry :
	                        cart.entrySet()) {

	                    ps.setInt(1, entry.getValue());
	                    ps.setInt(2, entry.getKey());

	                    ps.addBatch();
	                }

	                ps.executeBatch();
	            }
	            
	      // Commit transaction
	            con.commit();

	            System.out.println("\nOrder placed successfully!");
	            System.out.println("Order ID    : " + orderId);
	            System.out.println("Total Amount: " + total);

	            cart.clear();

	        } catch (Exception e) {

	            try {

	                if (con != null) {
	                    con.rollback();
	                }

	                System.out.println(
	                        "Transaction failed. Rollback completed.");

	            } catch (SQLException ex) {
	                ex.printStackTrace();
	            }

	            e.printStackTrace();

	        } finally {
	        
	        	  try {

	                  if (con != null) {
	                      con.setAutoCommit(true);
	                      con.close();
	                  }

	              } catch (SQLException e) {
	                  e.printStackTrace();
	              }
	          }
	      }
	 

// 6.Order Tracking
	 static void orderTracking() {

	        System.out.println("\n------------- ORDER TRACKING -------------");
	        System.out.println("1. Track Order by ID");
	        System.out.println("2. View Customer Orders");

	        System.out.print("Enter choice: ");
	        int choice = sc.nextInt();

	        switch (choice) {

	            case 1:
	                trackOrder();
	                break;

	            case 2:
	                customerOrders();
	                break;

	            default:
	                System.out.println("Invalid choice.");
	        }
	    }
	 
// sub 1.TrackOrder
	 static void trackOrder() {

	        System.out.print("Enter Order ID: ");
	        int orderId = sc.nextInt();
	        
	        String sql =
	                "SELECT orders.order_id, " +
	                "customers.customer_name, " +
	                "products.product_name, " +
	                "order_items.quantity, " +
	                "order_items.price, " +
	                "orders.total_amount, " +
	                "orders.status, " +
	                "orders.order_date " +

	                "FROM orders " +

	                "JOIN customers  " +
	                "ON orders.customer_id = customers.customer_id " +

	                "JOIN order_items " +
	                "ON orders.order_id = order_items.order_id " +

	                "JOIN products " +
	                "ON order_items.product_id = products.product_id " +

	                "WHERE orders.order_id = ?";
	        
	        try (Connection con = DBConnection.getConnection();
	                PreparedStatement ps = con.prepareStatement(sql)) {

	               ps.setInt(1, orderId);

	               ResultSet rs = ps.executeQuery();

	               boolean found = false;

	               while (rs.next()) {

	                   found = true;
	                   
	                   System.out.println("\nOrder ID      : "
	                           + rs.getInt("order_id"));

	                   System.out.println("Customer      : "
	                           + rs.getString("customer_name"));

	                   System.out.println("Product       : "
	                           + rs.getString("product_name"));

	                   System.out.println("Quantity      : "
	                           + rs.getInt("quantity"));

	                   System.out.println("Price         : "
	                           + rs.getDouble("price"));

	                   System.out.println("Total Amount  : "
	                           + rs.getDouble("total_amount"));

	                   System.out.println("Status        : "
	                           + rs.getString("status"));

	                   System.out.println("Order Date    : "
	                           + rs.getTimestamp("order_date"));

	                   System.out.println("--------------------------------------");
	               }
	               
	               if (!found) {
	                   System.out.println("Order not found.");
	               }

	           } catch (Exception e) {
	               e.printStackTrace();
	           }
	       }
	 
// sub 2.Customer Orders
	 static void customerOrders() {

	        System.out.print("Enter Customer ID: ");
	        int customerId = sc.nextInt();

	        String sql =
	                "SELECT orders.order_id, " +
	                "customers.customer_name, " +
	                "orders.order_date, " +
	                "orders.total_amount, " +
	                "orders.status " +

	                "FROM orders " +

	                "JOIN customers " +
	                "ON orders.customer_id = customers.customer_id " +

	                "WHERE customers.customer_id = ? " +

	                "ORDER BY orders.order_date DESC";
	        
	        try (Connection con = DBConnection.getConnection();
	                PreparedStatement ps = con.prepareStatement(sql)) {

	               ps.setInt(1, customerId);

	               ResultSet rs = ps.executeQuery();

	               System.out.println("\n------------- CUSTOMER ORDERS -------------");

	               boolean found = false;

	               while (rs.next()) {

	                   found = true;
	                   
	                   
	                   System.out.println(
	                           "Order ID     : "
	                           + rs.getInt("order_id"));

	                   System.out.println(
	                           "Customer     : "
	                           + rs.getString("customer_name"));

	                   System.out.println(
	                           "Order Date   : "
	                           + rs.getTimestamp("order_date"));

	                   System.out.println(
	                           "Total Amount : "
	                           + rs.getDouble("total_amount"));

	                   System.out.println(
	                           "Status       : "
	                           + rs.getString("status"));

	                   System.out.println("-------------------------------------------");
	               }
	               
	               if (!found) {
	                   System.out.println("No orders found.");
	               }

	           } catch (Exception e) {
	               e.printStackTrace();
	           }
        	 }
	            
}