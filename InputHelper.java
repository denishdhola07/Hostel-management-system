package p2;

import java.time.YearMonth;
import java.util.Scanner;

/**
 * Safe keyboard input helpers.
 * Every method reads a whole line, so typing letters instead of a number
 * shows a message instead of crashing the program.
 */
class InputHelper {

    static int readInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    static int readIntInRange(Scanner sc, String prompt, int min, int max, String errorMessage) {
        while (true) {
            int value = readInt(sc, prompt);
            if (value >= min && value <= max) {
                return value;
            }
            System.out.println(errorMessage);
        }
    }

    static String readNonEmpty(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            if (!line.isEmpty()) {
                return line;
            }
            System.out.println("This field can not be empty.");
        }
    }

    /** Indian mobile number: 10 digits starting with 6, 7, 8 or 9. */
    static String readMobile(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String number = sc.nextLine().trim();
            if (number.matches("[6-9]\\d{9}")) {
                return number;
            }
            System.out.println("Invalid mobile number. It must be 10 digits and start with 6, 7, 8 or 9.");
        }
    }

    static int readBirthYear(Scanner sc) {
        return readIntInRange(sc, "Enter Birth Year (YYYY): ", 2001, 2009,
                "Birth year should be between 2001 and 2009.");
    }

    static int readBirthMonth(Scanner sc) {
        return readIntInRange(sc, "Enter Birth Month (MM): ", 1, 12, "enter valid month (1-12)");
    }

    /** Checks the day against the real number of days in that month (leap years included). */
    static int readBirthDate(Scanner sc, int year, int month) {
        int days = YearMonth.of(year, month).lengthOfMonth();
        return readIntInRange(sc, "Enter Birth Date (DD): ", 1, days, "enter valid date (1-" + days + ")");
    }

    static boolean readYes(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim().equalsIgnoreCase("yes");
    }
}
