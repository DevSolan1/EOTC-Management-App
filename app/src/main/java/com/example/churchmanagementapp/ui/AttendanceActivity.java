package com.example.churchmanagementapp.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.AttendanceRecord;
import com.example.churchmanagementapp.data.model.ChurchEvent;
import com.example.churchmanagementapp.data.model.Member;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.ui.adapter.AttendanceAdapter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AttendanceActivity extends AppCompatActivity {
    public static final String EXTRA_EVENT_ID = "event_id";

    private AppDatabase db;
    private SessionManager session;
    private long eventId;
    private AttendanceAdapter adapter;
    private TextView textEventInfo;
    private ChurchEvent event;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_attendance);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);
        eventId = getIntent().getLongExtra(EXTRA_EVENT_ID, -1);
        if (eventId <= 0) {
            Toast.makeText(this, "Event not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("Take Attendance");
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        textEventInfo = findViewById(R.id.textEventInfo);
        RecyclerView recyclerView = findViewById(R.id.recyclerView);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        adapter = new AttendanceAdapter();
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Only Parish Admin records attendance; all others are view-only
        boolean isParishAdmin = session.getRole() == UserRole.PARISH_ADMIN;
        if (isParishAdmin) {
            toolbar.setTitle("Take Attendance");
            btnSave.setVisibility(View.VISIBLE);
            btnSave.setOnClickListener(v -> save());
        } else {
            toolbar.setTitle("View Attendance");
            btnSave.setVisibility(View.GONE);
            adapter.setReadOnly(true);
        }

        load();
    }

    private void load() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            event = db.churchEventDao().getById(eventId);
            if (event == null) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "Event not found", Toast.LENGTH_SHORT).show();
                    finish();
                });
                return;
            }
            List<Member> members = membersForEvent(event);
            Set<Long> present = new HashSet<>(db.attendanceDao().getPresentMemberIds(eventId));
            runOnUiThread(() -> {
                textEventInfo.setText(event.title + "\n" + event.getEventType().getDisplayName()
                        + " · " + event.eventDate + " · " + event.location);
                adapter.submit(members, present);
                if (members.isEmpty()) {
                    Toast.makeText(this, "No members in this event scope", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private List<Member> membersForEvent(ChurchEvent churchEvent) {
        if (churchEvent.parishId != null) {
            return db.memberDao().getByParishId(churchEvent.parishId);
        }
        if (churchEvent.woredaId != null) {
            List<Member> members = new ArrayList<>();
            for (Parish parish : db.parishDao().getByWoredaId(churchEvent.woredaId)) {
                members.addAll(db.memberDao().getByParishId(parish.id));
            }
            return members;
        }
        if (churchEvent.zonalId != null) {
            List<Member> members = new ArrayList<>();
            for (WoredaDiocese woreda : db.woredaDioceseDao().getByZonalId(churchEvent.zonalId)) {
                for (Parish parish : db.parishDao().getByWoredaId(woreda.id)) {
                    members.addAll(db.memberDao().getByParishId(parish.id));
                }
            }
            return members;
        }
        return db.memberDao().getAll();
    }

    private void save() {
        List<Long> presentIds = adapter.getPresentMemberIds();
        AppDatabase.DB_EXECUTOR.execute(() -> {
            db.attendanceDao().deleteByEventId(eventId);
            List<AttendanceRecord> records = new ArrayList<>();
            long now = System.currentTimeMillis();
            for (Long memberId : presentIds) {
                records.add(new AttendanceRecord(eventId, memberId, true, now));
            }
            if (!records.isEmpty()) {
                db.attendanceDao().insertAll(records);
            }
            int presentCount = presentIds.size();
            runOnUiThread(() -> {
                Toast.makeText(this, "Saved " + presentCount + " present", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }
}
