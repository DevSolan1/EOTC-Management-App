package com.example.churchmanagementapp.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.Announcement;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.ui.AnnouncementFormActivity;
import com.example.churchmanagementapp.ui.adapter.SimpleRowAdapter;
import com.google.android.material.button.MaterialButton;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AnnouncementsFragment extends Fragment {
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
        boolean canPublish = role != UserRole.CHURCH_MEMBER;
        btnAdd.setVisibility(canPublish ? View.VISIBLE : View.GONE);
        btnAdd.setText("Publish");
        btnAdd.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AnnouncementFormActivity.class)));

        adapter = new SimpleRowAdapter(row -> AppDatabase.DB_EXECUTOR.execute(() -> {
            Announcement item = db.announcementDao().getById(row.id);
            if (item == null) {
                return;
            }
            requireActivity().runOnUiThread(() -> new AlertDialog.Builder(requireContext())
                    .setTitle(item.title)
                    .setMessage(item.body + "\n\nScope: " + item.scope
                            + "\nBy: " + item.createdBy)
                    .setPositiveButton("OK", null)
                    .show());
        }));
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        loadAnnouncements();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) {
            loadAnnouncements();
        }
    }

    private void loadAnnouncements() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<Announcement> items;
            if (session.getRole() == UserRole.HOLY_SYNOD_ADMIN) {
                items = db.announcementDao().getAll();
            } else {
                items = db.announcementDao().getVisible(
                        session.getZonalId(), session.getWoredaId(), session.getParishId());
            }

            DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
            List<SimpleRowAdapter.Row> rows = new ArrayList<>();
            for (Announcement item : items) {
                rows.add(new SimpleRowAdapter.Row(
                        item.id,
                        item.title,
                        item.scope + " · " + format.format(new Date(item.createdAt))));
            }

            requireActivity().runOnUiThread(() -> {
                adapter.submit(rows);
                textEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                if (rows.isEmpty()) {
                    Toast.makeText(requireContext(), "No announcements for your scope", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}
