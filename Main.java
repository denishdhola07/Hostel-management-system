package p2;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        while (true) {
            System.out.println("\n======= Hostel Management System =======");
            System.out.println("1. Apply for New Admission");
            System.out.println("2. Student Login");
            System.out.println("3. Admin Login");
            System.out.println("4. Exit");

            try {
                int choice = InputHelper.readInt(sc, "Enter your choice: ");
                switch (choice) {
                    case 1:
                        Admission.applyForAdmission(sc);
                        break;
                    case 2:
                        StudentLogin.login(sc);
                        break;
                    case 3:
                        AdminLogin.login(sc);
                        break;
                    case 4:
                        System.out.println("Exiting... Thank you!");
                        sc.close();
                        return;
                    default:
                        System.out.println("Invalid choice. Please select 1 to 4.");
                }
            } catch (java.util.NoSuchElementException e) {
                System.out.println("\nInput closed. Exiting...");
                return;
            } catch (Exception e) {
                // keep the program running instead of crashing on an unexpected error
                System.out.println("Something went wrong: " + e.getMessage());
            }
        }
    }
}
