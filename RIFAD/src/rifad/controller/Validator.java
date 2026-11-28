package rifad.controller;

public class Validator {

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        return email != null && email.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    public static boolean isValidCnic(String cnic) {          // 13 digits, dashes allowed (UC1)
        return cnic != null && cnic.trim().replace("-", "").matches("\\d{13}");
    }

    public static boolean isValidPhone(String phone) {        // 11 digits, e.g. 03001234567
        return phone != null && phone.trim().matches("\\d{11}");
    }

    public static boolean isValidPassword(String password) {  // 8+ chars, a letter and a digit (UC1)
        if (password == null || password.length() < 8) return false;
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < password.length(); i++) {
            char c = password.charAt(i);
            if (Character.isLetter(c)) hasLetter = true;
            if (Character.isDigit(c)) hasDigit = true;
        }
        return hasLetter && hasDigit;
    }

    public static boolean isValidIncome(double income) {
        return income > 0 && !Double.isNaN(income) && !Double.isInfinite(income);
    }

    public static boolean isValidCreditScore(int score) {     // 300 to 850 (UC1, UC3)
        return score >= 300 && score <= 850;
    }
}
