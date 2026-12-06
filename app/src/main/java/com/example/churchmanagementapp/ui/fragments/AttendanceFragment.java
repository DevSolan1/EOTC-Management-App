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
import com.example.churchmanagementapp.data.model.ChurchEvent;
import com.example.churchmanagementapp.data.model.EventType;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.ui.AttendanceActivity;
import com.example.churchmanagementapp.ui.adapter.SimpleRowAdapter;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class AttendanceFragment extends Fragment {
    private SessionManager session;
    private AppDatabase db;
    private SimpleRowAdapter adapter;
    private TextView textEmpty;
    private int currentTab = 0;
    private final EventType[] attendanceTypes = {
            EventType.SUNDAY_SERVICE,
            EventType.PARISH_MEETING,
            EventType.TRAINING,
            EventType.YOUTH_EVENT
    };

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

        TabLayout tabLayout = view.findViewById(R.id.tabLayout);
        textEmpty = view.findViewById(R.id.textEmpty);
        RecyclerView recyclerView = view.findViewById(R.id.recyclerView);

        tabLayout.setVisibility(View.VISIBLE);
        tabLayout.addTab(tabLayout.newTab().setText("All"));
        tabLayout.addTab(tabLayout.newTab().setText("Sunday"));
        tabLayout.addTab(tabLayout.newTab().setText("Meetings"));
        tabLayout.addTab(tabLayout.newTab().setText("Trainings"));
        tabLayout.addTab(tabLayout.newTab().setText("Youth"));

        adapter = new SimpleRowAdapter(row -> {
            Intent intent = new Intent(requireContext(), AttendanceActivity.class);
            intent.putExtra(AttendanceActivity.EXTRA_EVENT_ID, row.id);
            startActivity(intent);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                loadEvents();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        loadEvents();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) {
            loadEvents();
        }
    }

    private void loadEvents() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<ChurchEvent> events = scopedEvents();
            EventType filter = currentTab == 0 ? null : attendanceTypes[currentTab - 1];
            List<SimpleRowAdapter.Row> rows = new ArrayList<>();
            for (ChurchEvent event : events) {
                if (filter != null && !filter.name().equals(event.eventType)) {
                    continue;
                }
                int present = db.attendanceDao().countPresent(event.id);
                int members = memberCount(event);
                rows.add(new SimpleRowAdapter.Row(
                        event.id,
                        event.title,
                        event.getEventType().getDisplayName()
                                + " · " + event.eventDate
                                + " · " + present + "/" + members + " present"));
            }
            requireActivity().runOnUiThread(() -> {
                adapter.submit(rows);
                textEmpty.setText("No events to take attendance");
                textEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private int memberCount(ChurchEvent event) {
        if (event.parishId != null) {
            return db.memberDao().countByParishId(event.parishId);
        }
        if (event.woredaId != null) {
            return db.memberDao().countByWoredaId(event.woredaId);
        }
        if (event.zonalId != null) {
            return db.memberDao().countByZonalId(event.zonalId);
        }
        return db.memberDao().count();
    }

    private List<ChurchEvent> scopedEvents() {
        UserRole role = session.getRole();
        if (role == UserRole.HOLY_SYNOD_ADMIN) {
            return db.churchEventDao().getAll();
        }
        if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
            return db.churchEventDao().getByZonalId(session.getZonalId());
        }
        if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
            return db.churchEventDao().getByWoredaId(session.getWoredaId());
        }
        if (session.getParishId() != null) {
            return db.churchEventDao().getByParishId(session.getParishId());
        }
        return db.churchEventDao().getAll();
    }
}
