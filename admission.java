package p2;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Scanner;

class Admission {
    public static void applyForAdmission(Scanner sc) {
        RuleLinkedList rules = new RuleLinkedList();

        rules.addRule("Eligibility: Minimum 80% in PCM. Valid contact and ID required.");
        rules.addRule("Conduct: Be respectful. No ragging, bullying, or misconduct.");
        rules.addRule("Timings: Entry by 9:00 PM. Night-outs need prior permission.");
        rules.addRule("Visitors: Allowed only in common areas during fixed hours.");
        rules.addRule("Cleanliness: Keep rooms and surroundings clean.");
        rules.addRule("Damage: Any damage to property will lead to a fine.");
        rules.addRule("Mess: Follow mess timings. No food wastage.");
        rules.addRule("Security: Carry ID card. Report any suspicious activity.");
        rules.addRule("Wi-Fi & Devices: For educational use only. No misuse.");
        rules.addRule("Discipline: Violations may lead to warnings, fines, or expulsion.");

        rules.displayRules();
        System.out.println("----------------------------------------");
        if (!InputHelper.readYes(sc, "Do you accept the terms and conditions? (yes/no): ")) {
            System.out.println("You must accept terms and conditions to apply.");
            return;
        }

        try {
            String firstName = InputHelper.readNonEmpty(sc, "Enter First Name: ");
            String lastName = InputHelper.readNonEmpty(sc, "Enter Last Name: ");

            int birthYear = InputHelper.readBirthYear(sc);
            int birthMonth = InputHelper.readBirthMonth(sc);
            InputHelper.readBirthDate(sc, birthYear, birthMonth);

            String studentContact = InputHelper.readMobile(sc, "Enter Student Contact Number: ");

            String studentId = studentContact;
            String s_password = firstName + "@" + birthYear;

            try (Connection con = DBConnection.getConnection()) {
                // the same mobile number must not be registered twice
                PreparedStatement check = con.prepareStatement("SELECT 1 FROM id_password WHERE id = ?");
                check.setString(1, studentId);
                ResultSet rs = check.executeQuery();
                if (rs.next()) {
                    System.out.println("This mobile number is already registered. Please login instead.");
                    return;
                }

                String query = "INSERT INTO id_password(id, password) VALUES (?, ?)";
                PreparedStatement insert = con.prepareStatement(query);
                insert.setString(1, studentId);
                insert.setString(2, s_password);
                insert.executeUpdate();
            }

            System.out.println("Registration successful!");
            System.out.println("Your Student ID: " + studentId);
            System.out.println("Your Password: " + s_password);
            System.out.println("You can now log in.");

        } catch (Exception ex) {
            System.out.println("Error: " + ex.getMessage());
        }
    }
}
