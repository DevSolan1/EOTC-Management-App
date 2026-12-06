package com.example.churchmanagementapp.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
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
import com.example.churchmanagementapp.ui.EventFormActivity;
import com.example.churchmanagementapp.ui.adapter.SimpleRowAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class EventsFragment extends Fragment {
    private SessionManager session;
    private AppDatabase db;
    private SimpleRowAdapter adapter;
    private TextView textEmpty;
    private int currentTab = 0;
    private final EventType[] tabTypes = EventType.values();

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
        MaterialButton btnAdd = view.findViewById(R.id.btnAdd);
        textEmpty = view.findViewById(R.id.textEmpty);
        RecyclerView recyclerView = view.findViewById(R.id.recyclerView);

        tabLayout.setVisibility(View.VISIBLE);
        tabLayout.addTab(tabLayout.newTab().setText("All"));
        for (EventType type : tabTypes) {
            tabLayout.addTab(tabLayout.newTab().setText(shortLabel(type)));
        }

        // Each role publishes only for their own unit; members cannot create events
        UserRole role = session.getRole();
        boolean canCreate = role == UserRole.PARISH_ADMIN
                || role == UserRole.WOREDA_ADMIN
                || role == UserRole.ZONAL_ADMIN
                || role == UserRole.HOLY_SYNOD_ADMIN;
        btnAdd.setVisibility(canCreate ? View.VISIBLE : View.GONE);
        btnAdd.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EventFormActivity.class)));

        adapter = new SimpleRowAdapter(this::onEventClicked);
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

    private String shortLabel(EventType type) {
        switch (type) {
            case HOLY_DAY:
                return "Holy Days";
            case CONFERENCE:
                return "Conferences";
            case TRAINING:
                return "Trainings";
            case YOUTH_EVENT:
                return "Youth";
            case PARISH_MEETING:
                return "Meetings";
            default:
                return "Sunday";
        }
    }

    private void onEventClicked(SimpleRowAdapter.Row row) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            ChurchEvent event = db.churchEventDao().getById(row.id);
            if (event == null) {
                return;
            }
            requireActivity().runOnUiThread(() -> showEventActions(event));
        });
    }

    private void showEventActions(ChurchEvent event) {
        String details = event.getEventType().getDisplayName()
                + "\nDate: " + event.eventDate
                + "\nLocation: " + event.location
                + "\n\n" + event.description;

        UserRole role = session.getRole();

        // Determine if this user owns/manages this event's scope
        boolean isEventOwner = false;
        if (role == UserRole.HOLY_SYNOD_ADMIN) {
            isEventOwner = true;
        } else if (role == UserRole.ZONAL_ADMIN
                && event.zonalId != null && event.zonalId.equals(session.getZonalId())
                && event.woredaId == null && event.parishId == null) {
            isEventOwner = true;
        } else if (role == UserRole.WOREDA_ADMIN
                && event.woredaId != null && event.woredaId.equals(session.getWoredaId())
                && event.parishId == null) {
            isEventOwner = true;
        } else if (role == UserRole.PARISH_ADMIN
                && event.parishId != null && event.parishId.equals(session.getParishId())) {
            isEventOwner = true;
        }

        // Only Parish Admin records attendance (they manage the members)
        boolean canTakeAttendance = role == UserRole.PARISH_ADMIN
                && event.parishId != null && event.parishId.equals(session.getParishId());

        if (!isEventOwner || role == UserRole.CHURCH_MEMBER) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(event.title)
                    .setMessage(details)
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
                .setTitle(event.title)
                .setMessage(details)
                .setNegativeButton("Close", null);

        if (canTakeAttendance) {
            builder.setPositiveButton("Attendance", (d, w) -> {
                Intent intent = new Intent(requireContext(), AttendanceActivity.class);
                intent.putExtra(AttendanceActivity.EXTRA_EVENT_ID, event.id);
                startActivity(intent);
            });
        }

        builder.setNeutralButton("Edit", (d, w) -> {
            Intent intent = new Intent(requireContext(), EventFormActivity.class);
            intent.putExtra(EventFormActivity.EXTRA_ID, event.id);
            startActivity(intent);
        });

        builder.show();
    }

    private void loadEvents() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<ChurchEvent> events = scopedEvents();
            EventType filter = currentTab == 0 ? null : tabTypes[currentTab - 1];
            List<SimpleRowAdapter.Row> rows = new ArrayList<>();
            for (ChurchEvent event : events) {
                if (filter != null && !filter.name().equals(event.eventType)) {
                    continue;
                }
                int present = db.attendanceDao().countPresent(event.id);
                rows.add(new SimpleRowAdapter.Row(
                        event.id,
                        event.title,
                        event.getEventType().getDisplayName()
                                + " · " + event.eventDate
                                + " · " + event.location
                                + " · Present: " + present));
            }
            requireActivity().runOnUiThread(() -> {
                adapter.submit(rows);
                textEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    /**
     * Each role sees their own unit's events PLUS everything published above them.
     * Holy Synod sees all. Zonal sees national + their zone. Woreda sees national + their zone + their woreda.
     * Parish/Member sees national + their zone + their woreda + their parish.
     */
    private List<ChurchEvent> scopedEvents() {
        UserRole role = session.getRole();
        if (role == UserRole.HOLY_SYNOD_ADMIN) {
            return db.churchEventDao().getAll();
        }

        List<ChurchEvent> all = db.churchEventDao().getAll();
        List<ChurchEvent> visible = new ArrayList<>();

        for (ChurchEvent event : all) {
            if (isEventVisibleTo(event, role)) {
                visible.add(event);
            }
        }
        return visible;
    }

    private boolean isEventVisibleTo(ChurchEvent event, UserRole role) {
        // National events (no scope IDs) are visible to everyone
        if (event.zonalId == null && event.woredaId == null && event.parishId == null) {
            return true;
        }
        // Zonal event visible to that zone and below
        if (event.woredaId == null && event.parishId == null && event.zonalId != null) {
            return event.zonalId.equals(session.getZonalId());
        }
        // Woreda event visible to that woreda and below
        if (event.parishId == null && event.woredaId != null) {
            if (role == UserRole.ZONAL_ADMIN) {
                return false; // woreda events are below zonal scope
            }
            return event.woredaId.equals(session.getWoredaId());
        }
        // Parish event — only visible to that parish
        if (event.parishId != null) {
            if (role == UserRole.ZONAL_ADMIN || role == UserRole.WOREDA_ADMIN) {
                return false;
            }
            return event.parishId.equals(session.getParishId());
        }
        return false;
    }
}
