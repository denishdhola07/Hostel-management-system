package p2;

import java.sql.*;
import java.util.Scanner;

class AdminLogin {
    static ActionStack actionHistory = new ActionStack();

    static final String ADMIN_ID = "admin";
    static final String ADMIN_PASSWORD = "admin@123";

    public static void login(Scanner sc) {
        System.out.print("Enter Admin ID: ");
        String id = sc.nextLine().trim();

        System.out.print("Enter Password: ");
        String password = sc.nextLine().trim();

        if (!id.equals(ADMIN_ID) || !password.equals(ADMIN_PASSWORD)) {
            System.out.println("Invalid admin credentials.");
            return;
        }
        System.out.println("Admin login successful.\n");

        while (true) {
            System.out.println("==== Admin Panel ====");
            System.out.println("1. Insert Hostel Images");
            System.out.println("2. Delete Hostel Image by Name");
            System.out.println("3. Approve Pending Student Applications");
            System.out.println("4. Update Student Information");
            System.out.println("5. Delete Student by ID");
            System.out.println("6. View All Payments");
            System.out.println("7. Approve Complaints");
            System.out.println("8. Approve Leave Requests");
            System.out.println("9. Last Admin Actions");
            System.out.println("10. Logout");
            int option = InputHelper.readInt(sc, "Choose option: ");

            switch (option) {
                case 1 -> {
                    System.out.print("Enter full path of image to insert: ");
                    // remove quotes that Windows "Copy as path" adds
                    String path = sc.nextLine().trim().replace("\"", "");
                    if (ImageHandler.insertSingleImageByPath(path)) {
                        actionHistory.push("Inserted image: " + path);
                    }
                }
                case 2 -> {
                    System.out.print("Enter image name to delete (e.g. Hostel_1.jpeg): ");
                    String imageName = sc.nextLine().trim();
                    if (ImageHandler.deleteImageByName(imageName)) {
                        actionHistory.push("Deleted image: " + imageName);
                    }
                }
                case 3 -> approvePendingApplications(sc);
                case 4 -> updateStudentInfo(sc);
                case 5 -> deleteStudentById(sc);
                case 6 -> viewPayments();
                case 7 -> approveComplaints(sc);
                case 8 -> approveLeaveRequests(sc);
                case 9 -> {
                    if (actionHistory.isEmpty()) {
                        System.out.println("No admin actions yet.");
                    } else {
                        actionHistory.displayAll();
                    }
                }
                case 10 -> {
                    System.out.println("Logging out of admin...");
                    return;
                }
                default -> System.out.println("Invalid option.");
            }
        }
    }

    public static void approveComplaints(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT * FROM complaints WHERE status = 'pending'";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            int count = 0;
            while (rs.next()) {
                count++;
                int id = rs.getInt("complaint_id");
                String sid = rs.getString("student_id");
                String desc = rs.getString("description");
                System.out.println("Complaint ID: " + id + " | Student: " + sid);
                System.out.println("Description: " + desc);

                if (InputHelper.readYes(sc, "Approve this complaint? (yes/no): ")) {
                    String update = "UPDATE complaints SET status = 'approved' WHERE complaint_id = ?";
                    PreparedStatement updatePst = con.prepareStatement(update);
                    updatePst.setInt(1, id);
                    updatePst.executeUpdate();
                    actionHistory.push("Approved complaint " + id + " of student " + sid);
                    System.out.println("Complaint approved.\n");
                } else {
                    System.out.println("Skipped.\n");
                }
            }
            if (count == 0) {
                System.out.println("No pending complaints.");
            }
            rs.close();
        } catch (SQLException e) {
            System.out.println("Error approving complaints: " + e.getMessage());
        }
    }

    public static void approveLeaveRequests(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT * FROM leave_requests WHERE status = 'pending'";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            int count = 0;
            while (rs.next()) {
                count++;
                int id = rs.getInt("leave_id");
                String sid = rs.getString("student_id");
                Date from = rs.getDate("leave_from");
                Date to = rs.getDate("leave_to");
                String reason = rs.getString("reason");

                System.out.println("Leave ID: " + id + " | Student: " + sid);
                System.out.println("From: " + from + " To: " + to);
                System.out.println("Reason: " + reason);

                if (InputHelper.readYes(sc, "Approve this leave? (yes/no): ")) {
                    String update = "UPDATE leave_requests SET status = 'approved' WHERE leave_id = ?";
                    PreparedStatement updatePst = con.prepareStatement(update);
                    updatePst.setInt(1, id);
                    updatePst.executeUpdate();
                    actionHistory.push("Approved leave " + id + " of student " + sid);
                    System.out.println("Leave approved.\n");
                } else {
                    System.out.println("Skipped.\n");
                }
            }
            if (count == 0) {
                System.out.println("No pending leave requests.");
            }
            rs.close();
        } catch (SQLException e) {
            System.out.println("Error approving leaves: " + e.getMessage());
        }
    }

    public static void viewPayments() {
        try (Connection conn = DBConnection.getConnection()) {
            Statement stmt = conn.createStatement();

            ResultSet rs = stmt.executeQuery("SELECT * FROM payments ORDER BY payment_date, payment_id");
            System.out.println("\n=== Payments List ===");
            int count = 0;
            while (rs.next()) {
                count++;
                System.out.println("Payment ID: " + rs.getInt("payment_id"));
                System.out.println("Student ID: " + rs.getString("student_id"));
                System.out.println("Amount: Rs." + rs.getDouble("amount_paid"));
                System.out.println("Method: " + rs.getString("payment_method"));
                System.out.println("Details: " + rs.getString("card_no"));
                System.out.println("Date: " + rs.getDate("payment_date"));
                System.out.println("------------------------");
            }
            if (count == 0) {
                System.out.println("No payments yet.");
            }

            // remaining fee is based on the room price of each approved student
            String summarySql = """
                SELECT s.student_id, s.room_price, COALESCE(SUM(p.amount_paid), 0) AS total
                FROM student_information s
                LEFT JOIN payments p ON p.student_id = s.student_id
                WHERE s.application_status = 'approved'
                GROUP BY s.student_id, s.room_price
                """;
            ResultSet sumRs = stmt.executeQuery(summarySql);
            System.out.println("\n=== Fee Summary (approved students) ===");
            while (sumRs.next()) {
                String sid = sumRs.getString("student_id");
                double fee = sumRs.getDouble("room_price");
                double paid = sumRs.getDouble("total");
                System.out.println("Student: " + sid + " | Fee: Rs." + fee + " | Paid: Rs." + paid
                        + " | Remaining: Rs." + Math.max(0, fee - paid));
            }
        } catch (SQLException e) {
            System.out.println("Error loading payments: " + e.getMessage());
        }
    }

    /** Frees one bed in the student's allocated room (if any). */
    static void freeRoom(Connection con, int floor, int room) throws SQLException {
        if (room == 0) return;
        PreparedStatement pst = con.prepareStatement(
                "UPDATE hostel_rooms SET occupied = occupied - 1 WHERE floor_no = ? AND room_no = ? AND occupied > 0");
        pst.setInt(1, floor);
        pst.setInt(2, room);
        pst.executeUpdate();
    }

    public static void updateStudentInfo(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {
            System.out.print("Enter Student ID to update: ");
            String studentId = sc.nextLine().trim();

            String checkSql = "SELECT * FROM student_information WHERE student_id = ?";
            PreparedStatement checkPst = con.prepareStatement(checkSql);
            checkPst.setString(1, studentId);
            ResultSet rs = checkPst.executeQuery();

            if (!rs.next()) {
                System.out.println("Student with ID " + studentId + " not found.");
                return;
            }
            String oldRoomType = rs.getString("room_type");
            int oldFloor = rs.getInt("allocated_floor");
            int oldRoom = rs.getInt("allocated_room");

            System.out.println("What do you want to update?");
            System.out.println("1. First Name");
            System.out.println("2. Last Name");
            System.out.println("3. Room Type");
            int choice = InputHelper.readInt(sc, "Enter choice: ");

            switch (choice) {
                case 1, 2 -> {
                    String field = (choice == 1) ? "first_name" : "last_name";
                    String newValue = InputHelper.readNonEmpty(sc,
                            "Enter new " + (choice == 1 ? "First" : "Last") + " Name: ");
                    PreparedStatement updatePst = con.prepareStatement(
                            "UPDATE student_information SET " + field + " = ? WHERE student_id = ?");
                    updatePst.setString(1, newValue);
                    updatePst.setString(2, studentId);
                    if (updatePst.executeUpdate() > 0) {
                        actionHistory.push("Updated " + field + " of student " + studentId);
                        System.out.println("Student information updated successfully.");
                    } else {
                        System.out.println("Update failed.");
                    }
                }
                case 3 -> {
                    String[] types = {"2-Sharing", "3-Sharing", "4-Sharing"};
                    int[] prices = {15000, 13000, 10000};
                    System.out.println("1. 2-Sharing  2. 3-Sharing  3. 4-Sharing");
                    int t = InputHelper.readIntInRange(sc, "Enter new Room Type: ", 1, 3, "enter valid choice (1-3)");
                    String newType = types[t - 1];
                    if (newType.equalsIgnoreCase(oldRoomType)) {
                        System.out.println("Student already has room type " + newType + ".");
                        return;
                    }

                    con.setAutoCommit(false);
                    freeRoom(con, oldFloor, oldRoom);
                    PreparedStatement updatePst = con.prepareStatement(
                            "UPDATE student_information SET room_type = ?, room_price = ?, application_status = 'pending', "
                                    + "allocated_floor = NULL, allocated_room = NULL WHERE student_id = ?");
                    updatePst.setString(1, newType);
                    updatePst.setInt(2, prices[t - 1]);
                    updatePst.setString(3, studentId);
                    updatePst.executeUpdate();
                    con.commit();

                    actionHistory.push("Changed room type of student " + studentId + " to " + newType);
                    System.out.println("Room type updated to " + newType + ". The application is pending again,"
                            + " approve it (option 3) to allocate a new room.");
                }
                default -> System.out.println("Invalid choice.");
            }

        } catch (SQLException e) {
            System.out.println("Error updating student info: " + e.getMessage());
        }
    }

    public static void deleteStudentById(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {
            System.out.print("Enter Student ID to delete: ");
            String studentId = sc.nextLine().trim();

            PreparedStatement find = con.prepareStatement(
                    "SELECT allocated_floor, allocated_room FROM student_information WHERE student_id = ?");
            find.setString(1, studentId);
            ResultSet rs = find.executeQuery();
            if (!rs.next()) {
                System.out.println("Student not found.");
                return;
            }
            int floor = rs.getInt("allocated_floor");
            int room = rs.getInt("allocated_room");

            if (!InputHelper.readYes(sc, "Are you sure you want to delete student with ID " + studentId + "? (yes/no): ")) {
                System.out.println("Deletion cancelled.");
                return;
            }

            con.setAutoCommit(false);
            try {
                // records that point to the student must be removed first (foreign keys)
                String[] childTables = {"attendance", "complaints", "laundry_requests", "leave_requests", "payments"};
                for (String table : childTables) {
                    PreparedStatement del = con.prepareStatement("DELETE FROM " + table + " WHERE student_id = ?");
                    del.setString(1, studentId);
                    del.executeUpdate();
                }
                freeRoom(con, floor, room);

                PreparedStatement deletePst = con.prepareStatement("DELETE FROM student_information WHERE student_id = ?");
                deletePst.setString(1, studentId);
                deletePst.executeUpdate();

                PreparedStatement deleteLogin = con.prepareStatement("DELETE FROM id_password WHERE id = ?");
                deleteLogin.setString(1, studentId);
                deleteLogin.executeUpdate();

                con.commit();
                actionHistory.push("Deleted student " + studentId);
                System.out.println("Student deleted successfully.");
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.out.println("Error deleting student: " + e.getMessage());
        }
    }

    private static void approvePendingApplications(Scanner sc) {
        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT student_id, first_name, last_name, room_type FROM student_information WHERE application_status = 'pending'";
            PreparedStatement pst = con.prepareStatement(sql);
            ResultSet rs = pst.executeQuery();

            StudentQueue pendingQueue = new StudentQueue();
            while (rs.next()) {
                String[] data = {
                        rs.getString("student_id"),
                        rs.getString("first_name") + " " + rs.getString("last_name"),
                        rs.getString("room_type")
                };
                pendingQueue.enqueue(data);
            }

            if (pendingQueue.isEmpty()) {
                System.out.println("No pending applications.");
                return;
            }

            while (!pendingQueue.isEmpty()) {
                String[] student = pendingQueue.dequeue();
                String id = student[0];
                String name = student[1];
                String roomType = student[2];

                System.out.println("Approve Application for: " + name + " | ID: " + id + " | Room Type: " + roomType);
                if (InputHelper.readYes(sc, "Approve? (yes/no): ")) {
                    if (RoomManager.allocateRoom(con, id, roomType)) {
                        actionHistory.push("Approved application of " + id);
                        System.out.println("Approved and room allocated.");
                    } else {
                        System.out.println("Approval failed. No rooms available.");
                    }
                } else {
                    System.out.println("Skipped.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Error during approval: " + e.getMessage());
        }
    }
}
