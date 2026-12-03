package p2;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

class StudentLogin {

    public static void login(Scanner sc) {
        System.out.print("Enter Student ID: ");
        String studentId = sc.nextLine().trim();

        System.out.print("Enter Password: ");
        String password = sc.nextLine().trim();

        try (Connection con = DBConnection.getConnection()) {
            String query = "SELECT * FROM id_password WHERE id = ? AND password = ?";
            PreparedStatement pst = con.prepareStatement(query);
            pst.setString(1, studentId);
            pst.setString(2, password);
            ResultSet rs = pst.executeQuery();

            if (rs.next()) {
                System.out.println("Login successful!\n");

                while (true) {
                    System.out.println("\n==== Student Menu ====");
                    System.out.println("1. Fill Admission Form");
                    System.out.println("2. View Admission Allotment Status");
                    System.out.println("3. Laundry Request");
                    System.out.println("4. Add Complaint");
                    System.out.println("5. Leave Request");
                    System.out.println("6. View Food Menu");
                    System.out.println("7. Mark Attendance");
                    System.out.println("8. View Attendance Report");
                    System.out.println("9. Make Payment");
                    System.out.println("10. Logout");
                    int option = InputHelper.readInt(sc, "Choose an option: ");

                    switch (option) {
                        case 1:
                            if (isFormAlreadyFilled(con, studentId)) {
                                System.out.println("You have already filled the admission form.");
                            } else {
                                fillAdmissionForm(sc, con, studentId, password);
                            }
                            break;
                        case 2:
                            showAdmissionStatus(con, studentId);
                            break;
                        case 3:
                            if (requireForm(con, studentId))
                                laundryRequest(sc, con, studentId);
                            break;
                        case 4:
                            if (requireForm(con, studentId))
                                addComplaint(sc, con, studentId);
                            break;
                        case 5:
                            if (requireForm(con, studentId))
                                leaveRequest(sc, con, studentId);
                            break;
                        case 6:
                            viewFoodMenu(con);
                            break;
                        case 7:
                            if (requireForm(con, studentId))
                                markAttendance(con, studentId);
                            break;
                        case 8:
                            viewAttendanceReport(con, studentId);
                            break;
                        case 9:
                            Payment payment = new Payment(sc);
                            payment.makePayment(con, studentId);
                            break;
                        case 10:
                            System.out.println("Logging out...\n");
                            return;
                        default:
                            System.out.println("Invalid option.");
                            break;
                    }
                }

            } else {
                System.out.println("Invalid credentials. Try again.");
            }
        } catch (SQLException ex) {
            System.out.println("Database Error: " + ex.getMessage());
        } catch (java.util.NoSuchElementException e) {
            throw e; // input closed, let Main handle it
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    /**
     * Laundry, complaints, leave and attendance are linked to student_information,
     * so the admission form must be filled first.
     */
    static boolean requireForm(Connection con, String studentId) throws SQLException {
        if (isFormAlreadyFilled(con, studentId)) {
            return true;
        }
        System.out.println("Please fill the admission form first (option 1).");
        return false;
    }

    static void markAttendance(Connection con, String studentId) {
        try {
            String checkSql = "SELECT * FROM attendance WHERE student_id = ? AND date = CURDATE()";
            PreparedStatement check = con.prepareStatement(checkSql);
            check.setString(1, studentId);
            ResultSet rs = check.executeQuery();

            if (rs.next()) {
                System.out.println("You have already marked attendance for today.");
                return;
            }

            String sql = "INSERT INTO attendance (student_id, date, status) VALUES (?, CURDATE(), 'Present')";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, studentId);

            int rows = pst.executeUpdate();
            if (rows > 0) {
                System.out.println("Attendance marked for today.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static void viewAttendanceReport(Connection con, String studentId) {
        try {
            String sql = "SELECT date, status FROM attendance WHERE student_id = ? ORDER BY date DESC";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, studentId);
            ResultSet rs = pst.executeQuery();

            System.out.println("\n==== Attendance Report ====");
            int count = 0;
            while (rs.next()) {
                System.out.println(rs.getDate("date") + " | " + rs.getString("status"));
                count++;
            }
            if (count == 0) {
                System.out.println("No attendance records found.");
            } else {
                System.out.println("Total days present: " + count);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static boolean isFormAlreadyFilled(Connection con, String studentId) throws SQLException {
        String checkQuery = "SELECT form_filled FROM student_information WHERE student_id = ?";
        PreparedStatement pst = con.prepareStatement(checkQuery);
        pst.setString(1, studentId);
        ResultSet rs = pst.executeQuery();
        return rs.next() && rs.getBoolean("form_filled");
    }

    static void showAdmissionStatus(Connection con, String studentId) throws SQLException {
        String query = "SELECT application_status, room_type, allocated_floor, allocated_room FROM student_information WHERE student_id = ?";
        PreparedStatement pst = con.prepareStatement(query);
        pst.setString(1, studentId);
        ResultSet rs = pst.executeQuery();

        if (rs.next()) {
            String status = rs.getString("application_status");
            System.out.println("Your admission status is: " + (status == null ? "PENDING" : status.toUpperCase()));
            int room = rs.getInt("allocated_room");
            if (room != 0) {
                System.out.println("Room Type: " + rs.getString("room_type") + " | Floor: "
                        + rs.getInt("allocated_floor") + " | Room No: " + room);
            }
        } else {
            System.out.println("No admission form found.");
        }
    }

    static void laundryRequest(Scanner sc, Connection con, String studentId) {
        try {
            int clothes = InputHelper.readIntInRange(sc, "Enter number of clothes for laundry: ", 1, 50,
                    "Number of clothes should be between 1 and 50.");

            String sql = "INSERT INTO laundry_requests (student_id, clothes_count, request_date, status) VALUES (?, ?, NOW(), 'pending')";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, studentId);
            pst.setInt(2, clothes);

            int rows = pst.executeUpdate();
            if (rows > 0) {
                System.out.println("Laundry request submitted for " + clothes + " clothes.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static void addComplaint(Scanner sc, Connection con, String studentId) {
        try {
            String complaint = InputHelper.readNonEmpty(sc, "Enter complaint details: ");

            String sql = "INSERT INTO complaints (student_id, description, status, complaint_date) VALUES (?, ?, 'pending', NOW())";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, studentId);
            pst.setString(2, complaint);

            int rows = pst.executeUpdate();
            if (rows > 0) {
                System.out.println("Complaint submitted successfully.");
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static LocalDate readDate(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String text = sc.nextLine().trim();
            try {
                return LocalDate.parse(text);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date. Use the format YYYY-MM-DD (example: 2026-12-25).");
            }
        }
    }

    static void leaveRequest(Scanner sc, Connection con, String studentId) {
        try {
            LocalDate start;
            while (true) {
                start = readDate(sc, "Enter leave start date (YYYY-MM-DD): ");
                if (!start.isBefore(LocalDate.now())) {
                    break;
                }
                System.out.println("Leave can not start in the past.");
            }
            LocalDate end;
            while (true) {
                end = readDate(sc, "Enter leave end date (YYYY-MM-DD): ");
                if (!end.isBefore(start)) {
                    break;
                }
                System.out.println("End date can not be before start date.");
            }
            String reason = InputHelper.readNonEmpty(sc, "Enter Reason for leave: ");

            String sql = "INSERT INTO leave_requests (student_id, leave_from, leave_to, reason, status) VALUES (?, ?, ?, ?, 'pending')";
            PreparedStatement pst = con.prepareStatement(sql);
            pst.setString(1, studentId);
            pst.setDate(2, Date.valueOf(start));
            pst.setDate(3, Date.valueOf(end));
            pst.setString(4, reason);

            int rows = pst.executeUpdate();
            if (rows > 0) {
                System.out.println("Leave request submitted from " + start + " to " + end);
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static void viewFoodMenu(Connection con) {
        try {
            String sql = "SELECT day, breakfast, lunch, dinner FROM food_menu "
                    + "ORDER BY FIELD(day, 'Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday')";
            Statement stmt = con.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            System.out.println("\n==== Weekly Food Menu ====");
            while (rs.next()) {
                System.out.println(rs.getString("day") + " | Breakfast: " + rs.getString("breakfast")
                        + " | Lunch: " + rs.getString("lunch")
                        + " | Dinner: " + rs.getString("dinner"));
            }
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static int readMarks(Scanner sc, String subject) {
        return InputHelper.readIntInRange(sc, "Enter " + subject + " Marks: ", 0, 100,
                "Marks should be between 0 to 100");
    }

    static void fillAdmissionForm(Scanner sc, Connection con, String studentId, String password) {
        try {
            System.out.println("Fill in your admission details:");

            String firstName = InputHelper.readNonEmpty(sc, "Enter First Name: ");
            String lastName = InputHelper.readNonEmpty(sc, "Enter Last Name: ");

            String email;
            while (true) {
                System.out.print("Enter Email: ");
                email = sc.nextLine().trim();
                if (email.endsWith("@gmail.com") && email.length() > "@gmail.com".length()) {
                    break;
                } else {
                    System.out.println("Email should end with '@gmail.com'");
                }
            }

            int birthYear = InputHelper.readBirthYear(sc);
            int birthMonth = InputHelper.readBirthMonth(sc);
            int birthDate = InputHelper.readBirthDate(sc, birthYear, birthMonth);

            String studentContact = InputHelper.readMobile(sc, "Enter Student Contact Number: ");

            String parentContact;
            while (true) {
                parentContact = InputHelper.readMobile(sc, "Enter Parent Contact Number: ");
                if (!parentContact.equals(studentContact)) {
                    break;
                }
                System.out.println("Parent contact number should be different from student contact number.");
            }

            int physics = readMarks(sc, "Physics");
            int chemistry = readMarks(sc, "Chemistry");
            int maths = readMarks(sc, "Maths");

            double percentage = (physics + chemistry + maths) / 3.0;
            System.out.printf("Your PCM percentage: %.2f%%%n", percentage);

            if (percentage < 80) {
                System.out.println("Sorry, you're not eligible for hostel admission as per eligibility criteria of Hostel");
                return;
            }
            System.out.println("Choose room type (vacancy shown):");

            String[] types = {"2-Sharing", "3-Sharing", "4-Sharing"};
            int[] prices = {15000, 13000, 10000};
            int[] vacancy = new int[types.length];

            for (int i = 0; i < types.length; i++) {
                vacancy[i] = RoomManager.getVacancy(con, types[i]);
                System.out.println((i + 1) + ". " + types[i] + " (Rs." + prices[i] + ") - Vacancy: " + vacancy[i]);
            }

            int roomChoice;
            while (true) {
                roomChoice = InputHelper.readIntInRange(sc, "Enter choice: ", 1, 3, "enter valid choice (1-3)");
                if (vacancy[roomChoice - 1] > 0) {
                    break;
                }
                System.out.println("This room type is full. Please choose another room type.");
            }

            String roomType = types[roomChoice - 1];
            int roomPrice = prices[roomChoice - 1];

            String insertQuery = """
            INSERT INTO student_information
            (student_id, password, first_name, last_name, email, birth_year, birth_month, birth_date, student_contact, parent_contact, physics_marks, chemistry_marks, maths_marks, form_filled, application_status, room_type, room_price)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

            PreparedStatement pst = con.prepareStatement(insertQuery);
            pst.setString(1, studentId);
            pst.setString(2, password);
            pst.setString(3, firstName);
            pst.setString(4, lastName);
            pst.setString(5, email);
            pst.setInt(6, birthYear);
            pst.setInt(7, birthMonth);
            pst.setInt(8, birthDate);
            pst.setString(9, studentContact);
            pst.setString(10, parentContact);
            pst.setInt(11, physics);
            pst.setInt(12, chemistry);
            pst.setInt(13, maths);
            pst.setBoolean(14, true);
            pst.setString(15, "pending");
            pst.setString(16, roomType);
            pst.setInt(17, roomPrice);

            int result = pst.executeUpdate();

            if (result > 0) {
                System.out.println("Admission form submitted successfully.");
                System.out.println("Room Type: " + roomType + " | Price: Rs." + roomPrice);
                showHostelFacilities(sc);
            } else {
                System.out.println("Failed to submit form.");
            }

        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static void showHostelFacilities(Scanner sc) {
        System.out.println(" Hostel Facilities Available:");
        System.out.println("- 24/7 Security");
        System.out.println("- Mess and Canteen");
        System.out.println("- Library and Wi-Fi");
        System.out.println("- Clean Bathrooms and Laundry");
        System.out.println("- Air-conditioned Rooms (optional)\n");

        if (InputHelper.readYes(sc, "Do you want to download hostel images? (yes/no): ")) {
            ImageHandler.downloadHostelImages(sc);
        } else {
            System.out.println("Thank you. You have completed the process.");
        }
    }
}
