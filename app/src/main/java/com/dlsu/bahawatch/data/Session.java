package com.dlsu.bahawatch.data;

import java.util.Locale;

/**
 * Who is using the app right now. In the real app this comes from Firebase Auth.
 * The prototype accepts any valid-looking email + password.
 */
public final class Session {

    private static boolean guest = true;
    private static String name = "Guest";
    private static String email = "";

    // Remembers the last registered account so logging in shows the right name
    private static String registeredName;
    private static String registeredEmail;

    private Session() { }

    public static void register(String fullName, String mail) {
        registeredName = fullName;
        registeredEmail = mail;
        logIn(mail);
    }

    public static void logIn(String mail) {
        guest = false;
        email = mail;
        if (mail.equalsIgnoreCase(registeredEmail)) {
            name = registeredName;
        } else {
            name = nameFromEmail(mail);
        }
    }

    public static void continueAsGuest() {
        guest = true;
        name = "Guest";
        email = "";
    }

    public static void logOut() {
        continueAsGuest();
    }

    public static boolean isGuest() {
        return guest;
    }

    public static String getName() {
        return name;
    }

    public static String getEmail() {
        return email;
    }

    public static String getInitials() {
        StringBuilder sb = new StringBuilder();
        for (String part : name.trim().split("\\s+")) {
            if (!part.isEmpty() && sb.length() < 2) sb.append(part.charAt(0));
        }
        return sb.toString().toUpperCase(Locale.ROOT);
    }

    /** "juan.dela.cruz@dlsu.edu.ph" -> "Juan Dela Cruz" */
    private static String nameFromEmail(String mail) {
        String local = mail.contains("@") ? mail.substring(0, mail.indexOf('@')) : mail;
        StringBuilder sb = new StringBuilder();
        for (String part : local.split("[._\\-]+")) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return sb.length() == 0 ? "Baha Watch User" : sb.toString();
    }
}
