package com.peoplesphere.spms.util;

public final class PasswordPolicy {
    private PasswordPolicy() {}

    /** Returns an error message, or null if the password is acceptable. */
    public static String validate(String password) {
        if (password == null || password.length() < 8) return "Password must be at least 8 characters long.";
        if (password.length() > 72) return "Password must not exceed 72 characters.";
        boolean letter = false, digit = false;
        for (char c : password.toCharArray()) {
            if (Character.isLetter(c)) letter = true;
            if (Character.isDigit(c)) digit = true;
        }
        if (!letter || !digit) return "Password must contain at least one letter and one digit.";
        return null;
    }
}
