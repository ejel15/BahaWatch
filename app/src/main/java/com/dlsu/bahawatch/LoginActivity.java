package com.dlsu.bahawatch;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.dlsu.bahawatch.data.Session;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Login screen backed by Room SQLite authentication with salted SHA-256 verification
 * and persistent login sessions.
 */
public class LoginActivity extends AppCompatActivity {

    private TextInputLayout tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Resume saved authenticated session automatically
        if (Session.hasSavedUserSession()) {
            goToMain();
            return;
        }

        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.til_email);
        tilPassword = findViewById(R.id.til_password);
        etEmail = findViewById(R.id.et_email);
        etPassword = findViewById(R.id.et_password);

        findViewById(R.id.btn_login).setOnClickListener(v -> attemptLogin());
        etPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin();
                return true;
            }
            return false;
        });

        findViewById(R.id.btn_go_register).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));

        findViewById(R.id.btn_demo_fill).setOnClickListener(v -> {
            etEmail.setText(Session.DEMO_EMAIL);
            etPassword.setText(Session.DEMO_PASSWORD);
            tilEmail.setError(null);
            tilPassword.setError(null);
        });

        findViewById(R.id.btn_guest).setOnClickListener(v -> {
            Session.continueAsGuest();
            goToMain();
        });
    }

    private void attemptLogin() {
        String email = text(etEmail);
        String password = text(etPassword);
        tilEmail.setError(null);
        tilPassword.setError(null);

        boolean ok = true;
        if (email.isEmpty()) {
            tilEmail.setError("Enter your email");
            ok = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email");
            ok = false;
        }
        if (password.length() < 6) {
            tilPassword.setError("Password must be at least 6 characters");
            ok = false;
        }
        if (!ok) return;

        Session.AuthResult result = Session.logIn(email, password);
        if (!result.success) {
            tilPassword.setError(result.error);
            return;
        }

        Toast.makeText(this, "Welcome back, " + Session.getName() + "!", Toast.LENGTH_SHORT).show();
        goToMain();
    }

    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    static String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }
}
