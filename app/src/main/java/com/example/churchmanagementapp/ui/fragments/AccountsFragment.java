package com.example.churchmanagementapp.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.User;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.ui.UserFormActivity;
import com.example.churchmanagementapp.ui.adapter.SimpleRowAdapter;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Shows accounts for the level directly below the current user and allows
 * creating new ones via UserFormActivity.
 */
public class AccountsFragment extends Fragment {
    private SessionManager session;
    private AppDatabase db;
    private SimpleRowAdapter adapter;
    private TextView textEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session = new SessionManager(requireContext());
        db = AppDatabase.getInstance(requireContext());

        MaterialButton btnAdd = view.findViewById(R.id.btnAdd);
        textEmpty = view.findViewById(R.id.textEmpty);
        RecyclerView recyclerView = view.findViewById(R.id.recyclerView);

        UserRole role = session.getRole();
        boolean canCreate = role == UserRole.HOLY_SYNOD_ADMIN
                || role == UserRole.ZONAL_ADMIN
                || role == UserRole.WOREDA_ADMIN;

        btnAdd.setVisibility(canCreate ? View.VISIBLE : View.GONE);
        btnAdd.setText("Create Account");
        btnAdd.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), UserFormActivity.class)));

        adapter = new SimpleRowAdapter(null); // read-only list
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        loadAccounts();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) loadAccounts();
    }

    private void loadAccounts() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            UserRole role = session.getRole();
            List<User> users = new ArrayList<>();

            switch (role) {
                case HOLY_SYNOD_ADMIN:
                    users = db.userDao().getZonalAdmins();
                    break;
                case ZONAL_ADMIN:
                    if (session.getZonalId() != null) {
                        users = db.userDao().getWoredaAdminsForZone(session.getZonalId());
                    }
                    break;
                case WOREDA_ADMIN:
                    if (session.getWoredaId() != null) {
                        users = db.userDao().getParishAdminsForWoreda(session.getWoredaId());
                    }
                    break;
                default:
                    break;
            }

            List<SimpleRowAdapter.Row> rows = new ArrayList<>();
            for (User u : users) {
                rows.add(new SimpleRowAdapter.Row(
                        u.id,
                        u.fullName,
                        u.getUserRole().getDisplayName() + " · @" + u.username));
            }

            List<SimpleRowAdapter.Row> finalRows = rows;
            requireActivity().runOnUiThread(() -> {
                adapter.submit(finalRows);
                textEmpty.setVisibility(finalRows.isEmpty() ? View.VISIBLE : View.GONE);
                if (finalRows.isEmpty()) textEmpty.setText("No accounts created yet");
            });
        });
    }
}
