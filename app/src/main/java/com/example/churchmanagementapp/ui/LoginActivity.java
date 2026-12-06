package com.example.churchmanagementapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.User;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {
    private TextInputEditText inputUsername;
    private TextInputEditText inputPassword;
    private TextView textError;
    private MaterialButton btnLogin;
    private SessionManager sessionManager;
    private AppDatabase database;
    private boolean isLoading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        if (sessionManager.isLoggedIn()) {
            openHome();
            return;
        }

        setContentView(R.layout.activity_login);
        database = AppDatabase.getInstance(this);

        inputUsername = findViewById(R.id.inputUsername);
        inputPassword = findViewById(R.id.inputPassword);
        textError     = findViewById(R.id.textError);
        btnLogin      = findViewById(R.id.btnLogin);

        // Clear error as soon as the user starts typing again
        TextWatcher clearError = new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                textError.setVisibility(View.GONE);
            }
            public void afterTextChanged(Editable s) {}
        };
        inputUsername.addTextChangedListener(clearError);
        inputPassword.addTextChangedListener(clearError);

        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    private void attemptLogin() {
        if (isLoading) return;

        String username = textOf(inputUsername);
        String password = textOf(inputPassword);
        if (username.isEmpty() || password.isEmpty()) {
            showError("Enter username and password");
            return;
        }

        setLoading(true);

        AppDatabase.DB_EXECUTOR.execute(() -> {
            // Small delay so seed can finish on first launch
            try { Thread.sleep(300); } catch (InterruptedException ignored) {}
            User user = database.userDao().login(username, password);
            runOnUiThread(() -> {
                setLoading(false);
                if (user == null) {
                    showError("Invalid username or password");
                    return;
                }
                sessionManager.saveSession(user);
                Toast.makeText(this, "Welcome, " + user.fullName, Toast.LENGTH_SHORT).show();
                openHome();
            });
        });
    }

    private void setLoading(boolean loading) {
        isLoading = loading;
        btnLogin.setText(loading ? "Signing in…" : getString(R.string.sign_in));
        btnLogin.setEnabled(!loading);
        btnLogin.setAlpha(loading ? 0.75f : 1f);
    }

    private void openHome() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }

    private void showError(String message) {
        textError.setText(message);
        textError.setVisibility(View.VISIBLE);
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
