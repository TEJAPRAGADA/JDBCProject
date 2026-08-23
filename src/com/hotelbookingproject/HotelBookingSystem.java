package com.hotelbookingproject;
 
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Scanner;
 
public class HotelBookingSystem {
 
    static Scanner sc = new Scanner(System.in);
 
    public static void main(String[] args) {
 
        TableCreations.createTables();
 
        while (true) {
            System.out.println("\n ----HOTEL ROOM BOOKING SYSTEM----");
            System.out.println("1. Add Room");
            System.out.println("2. Add Customer");
            System.out.println("3. Room Availability");
            System.out.println("4. Booking");
            System.out.println("5. Check-In");
            System.out.println("6. Check-Out");
            System.out.println("7. Billing");
            System.out.println("8. Exit");
 
            System.out.print("Enter the choice : ");
            int choice = sc.nextInt();
 
            switch (choice) {
                case 1: addRoom(); break;
                case 2: addCustomer(); break;
                case 3: roomAvailability(); break;
                case 4: booking(); break;
                case 5: checkIn(); break;
                case 6: checkOut(); break;
                case 7: billing(); break;
                case 8:
                    System.out.println("Thank you for using Hotel Booking System!");
                    System.exit(0);
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        }
    }
 
    // ---------------- Add Room (setup helper) ----------------
    static void addRoom() {
 
        System.out.print("Enter room number: ");
        String roomNumber = sc.next();
 
        System.out.print("Enter room type (SINGLE/DOUBLE/SUITE): ");
        String roomType = sc.next();
 
        System.out.print("Enter price per night: ");
        double price = sc.nextDouble();
 
        String sql = "INSERT INTO rooms(room_number, room_type, price_per_night) VALUES (?, ?, ?)";
 
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
 
            ps.setString(1, roomNumber);
            ps.setString(2, roomType);
            ps.setDouble(3, price);
 
            ps.executeUpdate();
            System.out.println("Room added successfully....");
 
        } catch (Exception e) {
            e.printStackTrace();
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
 
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
 
    // ---------------- 1. Room Availability ----------------
    static void roomAvailability() {
 
        String sql = "SELECT * FROM rooms WHERE status = 'AVAILABLE'";
 
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
 
            System.out.println("\n-----AVAILABLE ROOMS-----");
            System.out.printf("%-8s %-12s %-12s %-15s%n",
                    "ID", "Room No", "Type", "Price/Night");
            System.out.println("-------------------------------------------");
 
            while (rs.next()) {
                System.out.printf("%-8d %-12s %-12s %-15.2f%n",
                        rs.getInt("room_id"),
                        rs.getString("room_number"),
                        rs.getString("room_type"),
                        rs.getDouble("price_per_night"));
            }
 
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
 
    // ---------------- 2. Booking (Transaction + Date Operations) ----------------
    static void booking() {
 
        roomAvailability();
 
        System.out.print("\nEnter Room ID to book: ");
        int roomId = sc.nextInt();
 
        System.out.print("Enter Customer ID: ");
        int customerId = sc.nextInt();
 
        System.out.print("Enter check-in date (yyyy-MM-dd): ");
        String checkInStr = sc.next();
 
        System.out.print("Enter check-out date (yyyy-MM-dd): ");
        String checkOutStr = sc.next();
 
        LocalDate checkInDate = LocalDate.parse(checkInStr);
        LocalDate checkOutDate = LocalDate.parse(checkOutStr);
 
        if (!checkOutDate.isAfter(checkInDate)) {
            System.out.println("Check-out date must be after check-in date.");
            return;
        }
 
        long nights = ChronoUnit.DAYS.between(checkInDate, checkOutDate);
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);
 
            // Verify room is available
            String roomSQL = "SELECT price_per_night, status FROM rooms WHERE room_id = ?";
            double pricePerNight;
 
            try (PreparedStatement ps = con.prepareStatement(roomSQL)) {
                ps.setInt(1, roomId);
                ResultSet rs = ps.executeQuery();
 
                if (!rs.next()) {
                    System.out.println("Room not found.");
                    con.rollback();
                    return;
                }
 
                if (!rs.getString("status").equals("AVAILABLE")) {
                    System.out.println("Room is not available.");
                    con.rollback();
                    return;
                }
 
                pricePerNight = rs.getDouble("price_per_night");
            }
 
            double totalAmount = pricePerNight * nights;
 
            // Insert booking
            String bookingSQL =
                    "INSERT INTO bookings(customer_id, room_id, check_in_date, check_out_date, total_amount, status) " +
                    "VALUES (?, ?, ?, ?, ?, 'BOOKED')";
 
            int bookingId;
 
            try (PreparedStatement ps = con.prepareStatement(bookingSQL, Statement.RETURN_GENERATED_KEYS)) {
 
                ps.setInt(1, customerId);
                ps.setInt(2, roomId);
                ps.setDate(3, Date.valueOf(checkInDate));
                ps.setDate(4, Date.valueOf(checkOutDate));
                ps.setDouble(5, totalAmount);
 
                ps.executeUpdate();
 
                ResultSet keys = ps.getGeneratedKeys();
                keys.next();
                bookingId = keys.getInt(1);
            }
 
            // Update room status
            String updateRoomSQL = "UPDATE rooms SET status = 'BOOKED' WHERE room_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateRoomSQL)) {
                ps.setInt(1, roomId);
                ps.executeUpdate();
            }
 
            con.commit();
 
            System.out.println("\nBooking successful!");
            System.out.println("Booking ID   : " + bookingId);
            System.out.println("Nights       : " + nights);
            System.out.println("Total Amount : " + totalAmount);
 
        } catch (Exception e) {
            try {
                if (con != null) con.rollback();
                System.out.println("Transaction failed. Rollback completed.");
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
 
    // ---------------- 3. Check-In (Transaction + Date Operations) ----------------
    static void checkIn() {
 
        System.out.print("Enter Booking ID: ");
        int bookingId = sc.nextInt();
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);
 
            // Fetch booking + room
            String checkSQL = "SELECT room_id, status FROM bookings WHERE booking_id = ?";
            int roomId;
 
            try (PreparedStatement ps = con.prepareStatement(checkSQL)) {
                ps.setInt(1, bookingId);
                ResultSet rs = ps.executeQuery();
 
                if (!rs.next()) {
                    System.out.println("Booking not found.");
                    con.rollback();
                    return;
                }
 
                if (!rs.getString("status").equals("BOOKED")) {
                    System.out.println("Booking is not in BOOKED state.");
                    con.rollback();
                    return;
                }
 
                roomId = rs.getInt("room_id");
            }
 
            // Update booking: actual check-in = now, status = CHECKED_IN
            String updateBookingSQL =
                    "UPDATE bookings SET actual_check_in = ?, status = 'CHECKED_IN' WHERE booking_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateBookingSQL)) {
                ps.setTimestamp(1, Timestamp.valueOf(java.time.LocalDateTime.now()));
                ps.setInt(2, bookingId);
                ps.executeUpdate();
            }
 
            // Update room status: OCCUPIED
            String updateRoomSQL = "UPDATE rooms SET status = 'OCCUPIED' WHERE room_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateRoomSQL)) {
                ps.setInt(1, roomId);
                ps.executeUpdate();
            }
 
            con.commit();
            System.out.println("Check-in successful for Booking ID " + bookingId);
 
        } catch (Exception e) {
            try {
                if (con != null) con.rollback();
                System.out.println("Transaction failed. Rollback completed.");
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
 
    // ---------------- 4. Check-Out (Transaction + Date Operations) ----------------
    static void checkOut() {
 
        System.out.print("Enter Booking ID: ");
        int bookingId = sc.nextInt();
 
        Connection con = null;
 
        try {
            con = DBConnection.getConnection();
            con.setAutoCommit(false);
 
            String checkSQL = "SELECT room_id, status FROM bookings WHERE booking_id = ?";
            int roomId;
 
            try (PreparedStatement ps = con.prepareStatement(checkSQL)) {
                ps.setInt(1, bookingId);
                ResultSet rs = ps.executeQuery();
 
                if (!rs.next()) {
                    System.out.println("Booking not found.");
                    con.rollback();
                    return;
                }
 
                if (!rs.getString("status").equals("CHECKED_IN")) {
                    System.out.println("Booking is not in CHECKED_IN state.");
                    con.rollback();
                    return;
                }
 
                roomId = rs.getInt("room_id");
            }
 
            // Update booking: actual check-out = now, status = CHECKED_OUT
            String updateBookingSQL =
                    "UPDATE bookings SET actual_check_out = ?, status = 'CHECKED_OUT' WHERE booking_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateBookingSQL)) {
                ps.setTimestamp(1, Timestamp.valueOf(java.time.LocalDateTime.now()));
                ps.setInt(2, bookingId);
                ps.executeUpdate();
            }
 
            // Update room status: AVAILABLE again
            String updateRoomSQL = "UPDATE rooms SET status = 'AVAILABLE' WHERE room_id = ?";
 
            try (PreparedStatement ps = con.prepareStatement(updateRoomSQL)) {
                ps.setInt(1, roomId);
                ps.executeUpdate();
            }
 
            con.commit();
            System.out.println("Check-out successful for Booking ID " + bookingId);
 
        } catch (Exception e) {
            try {
                if (con != null) con.rollback();
                System.out.println("Transaction failed. Rollback completed.");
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
 
    // ---------------- 5. Billing ----------------
    static void billing() {
 
        System.out.print("Enter Booking ID: ");
        int bookingId = sc.nextInt();
 
        String sql =
                "SELECT bookings.booking_id, customers.customer_name, rooms.room_number, " +
                "rooms.room_type, bookings.check_in_date, bookings.check_out_date, " +
                "bookings.actual_check_in, bookings.actual_check_out, " +
                "bookings.total_amount, bookings.status " +
                "FROM bookings " +
                "JOIN customers ON bookings.customer_id = customers.customer_id " +
                "JOIN rooms ON bookings.room_id = rooms.room_id " +
                "WHERE bookings.booking_id = ?";
 
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
 
            ps.setInt(1, bookingId);
            ResultSet rs = ps.executeQuery();
 
            if (rs.next()) {
                System.out.println("\n---------------- INVOICE ----------------");
                System.out.println("Booking ID       : " + rs.getInt("booking_id"));
                System.out.println("Customer         : " + rs.getString("customer_name"));
                System.out.println("Room             : " + rs.getString("room_number") + " (" + rs.getString("room_type") + ")");
                System.out.println("Check-in Date    : " + rs.getDate("check_in_date"));
                System.out.println("Check-out Date   : " + rs.getDate("check_out_date"));
                System.out.println("Actual Check-in  : " + rs.getTimestamp("actual_check_in"));
                System.out.println("Actual Check-out : " + rs.getTimestamp("actual_check_out"));
                System.out.println("Status           : " + rs.getString("status"));
                System.out.println("------------------------------------------");
                System.out.println("TOTAL AMOUNT     : " + rs.getDouble("total_amount"));
                System.out.println("------------------------------------------");
            } else {
                System.out.println("Booking not found.");
            }
 
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}