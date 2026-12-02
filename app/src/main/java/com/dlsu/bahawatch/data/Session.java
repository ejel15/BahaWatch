package com.dlsu.bahawatch.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.dlsu.bahawatch.data.db.BahaWatchDatabase;
import com.dlsu.bahawatch.data.db.UserDao;
import com.dlsu.bahawatch.data.db.UserEntity;
import com.dlsu.bahawatch.util.PasswordHasher;

import java.util.Locale;

/**
 * Manages authenticated user sessions backed by Room SQLite accounts and SharedPreferences.
 * Supports real account registration, salted SHA-256 credential validation, persistent sign-in,
 * and guest read-only browsing mode.
 */
public final class Session {

    public static final String DEMO_EMAIL = "juan.dela.cruz@dlsu.edu.ph";
    public static final String DEMO_PASSWORD = "password123";
    public static final String DEMO_NAME = "Juan Dela Cruz";

    private static final String PREFS_NAME = "bahawatch_session";
    private static final String KEY_LOGGED_IN = "logged_in";
    private static final String KEY_GUEST = "guest";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_NAME = "name";

    private static SharedPreferences prefs;
    private static UserDao userDao;

    private static boolean guest = true;
    private static String name = "Guest";
    private static String email = "";

    private Session() { }

    /** Result returned by login/register attempts with user-facing error details. */
    public static final class AuthResult {
        public final boolean success;
        public final String error;

        private AuthResult(boolean success, String error) {
            this.success = success;
            this.error = error;
        }

        public static AuthResult ok() {
            return new AuthResult(true, null);
        }

        public static AuthResult fail(String message) {
            return new AuthResult(false, message);
        }
    }

    /** Initializes session state from SharedPreferences and ensures the demo account exists. */
    public static void init(Context context) {
        Context app = context.getApplicationContext();
        prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        userDao = BahaWatchDatabase.getInstance(app).userDao();

        ensureDemoAccount();

        boolean wasLoggedIn = prefs.getBoolean(KEY_LOGGED_IN, false);
        boolean wasGuest = prefs.getBoolean(KEY_GUEST, true);
        if (wasLoggedIn && !wasGuest) {
            String savedEmail = prefs.getString(KEY_EMAIL, "");
            UserEntity user = savedEmail.isEmpty() ? null : userDao.findByEmail(savedEmail);
            if (user != null) {
                guest = false;
                email = user.email;
                name = user.fullName;
                return;
            }
        }
        guest = true;
        name = "Guest";
        email = "";
    }

    private static void ensureDemoAccount() {
        if (userDao.findByEmail(DEMO_EMAIL) == null) {
            String salt = PasswordHasher.generateSalt();
            String hash = PasswordHasher.hash(DEMO_PASSWORD, salt);
            userDao.insert(new UserEntity(DEMO_EMAIL, DEMO_NAME, hash, salt, System.currentTimeMillis()));
        }
    }

    public static boolean hasSavedUserSession() {
        return !guest && email != null && !email.isEmpty();
    }

    /** Registers a new account in Room SQLite and starts an authenticated session. */
    public static AuthResult register(String fullName, String mail, String password) {
        String normalizedEmail = mail.trim().toLowerCase(Locale.ROOT);
        if (userDao.findByEmail(normalizedEmail) != null) {
            return AuthResult.fail("An account with this email already exists.");
        }

        String salt = PasswordHasher.generateSalt();
        String hash = PasswordHasher.hash(password, salt);
        UserEntity entity = new UserEntity(
                normalizedEmail, fullName.trim(), hash, salt, System.currentTimeMillis()
        );
        userDao.insert(entity);

        persistUserSession(entity.email, entity.fullName);
        BahaWatchRepository.ensureDefaultPlacesForCurrentUser();
        return AuthResult.ok();
    }

    /** Validates email and password against stored salted SHA-256 hash in Room SQLite. */
    public static AuthResult logIn(String mail, String password) {
        String normalizedEmail = mail.trim().toLowerCase(Locale.ROOT);
        UserEntity user = userDao.findByEmail(normalizedEmail);
        if (user == null) {
            return AuthResult.fail("No account found for this email. Create an account or use the demo login.");
        }
        if (!PasswordHasher.verify(password, user.passwordSalt, user.passwordHash)) {
            return AuthResult.fail("Incorrect password. Please try again.");
        }

        persistUserSession(user.email, user.fullName);
        BahaWatchRepository.ensureDefaultPlacesForCurrentUser();
        return AuthResult.ok();
    }

    public static void continueAsGuest() {
        guest = true;
        name = "Guest";
        email = "";
        if (prefs != null) {
            prefs.edit()
                    .putBoolean(KEY_LOGGED_IN, false)
                    .putBoolean(KEY_GUEST, true)
                    .remove(KEY_EMAIL)
                    .remove(KEY_NAME)
                    .apply();
        }
    }

    public static void logOut() {
        FilterState.reset();
        continueAsGuest();
    }

    private static void persistUserSession(String userEmail, String userName) {
        guest = false;
        email = userEmail;
        name = userName;
        if (prefs != null) {
            prefs.edit()
                    .putBoolean(KEY_LOGGED_IN, true)
                    .putBoolean(KEY_GUEST, false)
                    .putString(KEY_EMAIL, userEmail)
                    .putString(KEY_NAME, userName)
                    .apply();
        }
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
            if (!part.isEmpty() && sb.length() < 2) {
                sb.append(part.charAt(0));
            }
        }
        return sb.length() == 0 ? "BW" : sb.toString().toUpperCase(Locale.ROOT);
    }
}
