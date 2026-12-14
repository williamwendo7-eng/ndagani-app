package com.ndagani.tools;

import com.ndagani.security.PasswordHasher;

/**
 * Prints the salted PBKDF2 hash of a password, to paste into the users table.
 * Usage: run with the password as the first argument.
 */
public class PasswordTool {
    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println("Usage: PasswordTool <password>");
            return;
        }
        System.out.println(PasswordHasher.hash(args[0]));
    }
}
