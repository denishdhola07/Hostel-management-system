package p2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Scanner;

class Payment {
    private final Scanner sc;

    Payment(Scanner sc) {
        this.sc = sc; // use the same Scanner as the rest of the program
    }

    /** Total amount already paid by a student. */
    static double getTotalPaid(Connection conn, String studentId) throws Exception {
        PreparedStatement pst = conn.prepareStatement(
                "SELECT COALESCE(SUM(amount_paid), 0) AS total FROM payments WHERE student_id = ?");
        pst.setString(1, studentId);
        ResultSet rs = pst.executeQuery();
        return rs.next() ? rs.getDouble("total") : 0;
    }

    public void makePayment(Connection conn, String studentId) throws Exception {
        String sqlCheck = "SELECT allocated_floor, allocated_room, room_price FROM student_information WHERE student_id = ?";
        PreparedStatement pstCheck = conn.prepareStatement(sqlCheck);
        pstCheck.setString(1, studentId);
        ResultSet rsCheck = pstCheck.executeQuery();

        int roomPrice;
        if (rsCheck.next()) {
            int floor = rsCheck.getInt("allocated_floor");
            int room = rsCheck.getInt("allocated_room");
            roomPrice = rsCheck.getInt("room_price");

            if (floor == 0 || room == 0) {
                System.out.println(" Payment not allowed. Your admission is not yet approved / room not allocated.");
                return;
            }
        } else {
            System.out.println(" Student not found. Please fill the admission form first.");
            return;
        }

        // the fee is the price of the room the student chose, minus what is already paid
        double amount = roomPrice - getTotalPaid(conn, studentId);
        if (amount <= 0) {
            System.out.println(" Your hostel fee is already fully paid. Thank you!");
            return;
        }

        System.out.println("\n== Payment Menu ==");
        System.out.println("Amount to pay: Rs." + amount);
        System.out.println("1. Pay by UPI");
        System.out.println("2. Pay by Debit Card");
        int choice = InputHelper.readInt(sc, "Choose option: ");

        switch (choice) {
            case 1:
                System.out.print("Enter UPI ID: ");
                String upi = sc.nextLine().trim();
                if (!upi.matches("^[\\w.-]+@[\\w]+$")) {
                    System.out.println(" Invalid UPI format. Payment cancelled.");
                    return;
                }
                insertPayment(conn, studentId, amount, "UPI", upi);
                break;

            case 2:
                System.out.print("Enter Debit Card (16 digits): ");
                String card_no = sc.nextLine().replace(" ", "");
                if (!card_no.matches("\\d{16}")) {
                    System.out.println(" Invalid card number. Payment cancelled.");
                    return;
                }
                // never store a full card number in the database, keep only the last 4 digits
                String maskedCard = "XXXX-XXXX-XXXX-" + card_no.substring(12);
                insertPayment(conn, studentId, amount, "Debit Card", maskedCard);
                break;

            default:
                System.out.println(" Invalid choice");
        }
    }

    private void insertPayment(Connection conn, String studentId, double amount, String method, String card_no) throws Exception {
        String sql = "INSERT INTO payments (student_id, amount_paid, payment_method, payment_date, card_no) VALUES (?, ?, ?, CURDATE(), ?)";
        PreparedStatement pst = conn.prepareStatement(sql);
        pst.setString(1, studentId);
        pst.setDouble(2, amount);
        pst.setString(3, method);
        pst.setString(4, card_no);

        int rows = pst.executeUpdate();
        if (rows > 0) {
            System.out.println(" Payment Successful: Rs." + amount + " via " + method);
        } else {
            System.out.println(" Payment Failed.");
        }
    }
}
