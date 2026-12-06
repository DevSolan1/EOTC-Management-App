package com.example.churchmanagementapp;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.ui.HomeActivity;
import com.example.churchmanagementapp.ui.LoginActivity;

public class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        SessionManager sessionManager = new SessionManager(this);
        Intent intent = sessionManager.isLoggedIn()
                ? new Intent(this, HomeActivity.class)
                : new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
}
