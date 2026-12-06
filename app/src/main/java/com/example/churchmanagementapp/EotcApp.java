package com.example.churchmanagementapp;

import android.app.Application;

import com.example.churchmanagementapp.data.db.AppDatabase;

public class EotcApp extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        AppDatabase.getInstance(this);
    }
}
