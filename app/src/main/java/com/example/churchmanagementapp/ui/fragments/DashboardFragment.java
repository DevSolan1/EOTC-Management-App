package com.example.churchmanagementapp.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.Announcement;
import com.example.churchmanagementapp.data.model.ChurchEvent;
import com.example.churchmanagementapp.data.model.Member;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.data.model.ZonalDiocese;
import com.example.churchmanagementapp.util.DateRange;
import com.google.android.material.bottomsheet.BottomSheetDialog;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class DashboardFragment extends Fragment {
    private enum Kind {
        ZONES, WOREDAS, PARISHES, MEMBERS, EVENTS, WEEKLY_ATTENDANCE, MONTHLY_ATTENDANCE, NOTICES
    }

    private SessionManager session;
    private AppDatabase db;
    private TextView textWelcome;
    private TextView textScope;
    private GridLayout statsGrid;
    private LinearLayout recentAnnouncements;
    private LinearLayout upcomingEvents;
    private final int[] accents = {
            R.color.eotc_green, R.color.eotc_gold, R.color.eotc_red, R.color.eotc_green_dark
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session = new SessionManager(requireContext());
        db = AppDatabase.getInstance(requireContext());
        textWelcome = view.findViewById(R.id.textWelcome);
        textScope = view.findViewById(R.id.textScope);
        statsGrid = view.findViewById(R.id.statsGrid);
        recentAnnouncements = view.findViewById(R.id.recentAnnouncements);
        upcomingEvents = view.findViewById(R.id.upcomingEvents);

        textWelcome.setText("Welcome, " + session.getFullName());
        textScope.setText(session.getRole().getDisplayName());
        loadDashboard();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) {
            loadDashboard();
        }
    }

    private void loadDashboard() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            UserRole role = session.getRole();
            List<Stat> stats = new ArrayList<>();
            List<Announcement> announcements;
            List<ChurchEvent> events;

            switch (role) {
                case HOLY_SYNOD_ADMIN:
                    stats.add(new Stat(String.valueOf(db.zonalDioceseDao().count()), "Zonal Dioceses", Kind.ZONES));
                    stats.add(new Stat(String.valueOf(db.woredaDioceseDao().count()), "Woreda Dioceses", Kind.WOREDAS));
                    stats.add(new Stat(String.valueOf(db.parishDao().count()), "Parishes", Kind.PARISHES));
                    stats.add(new Stat(String.valueOf(db.memberDao().count()), "Members", Kind.MEMBERS));
                    stats.add(new Stat(String.valueOf(db.churchEventDao().count()), "Events", Kind.EVENTS));
                    stats.add(new Stat(String.valueOf(db.attendanceDao().presentBetween(
                            DateRange.monthStart(), DateRange.monthEnd())), "Monthly Attendance", Kind.MONTHLY_ATTENDANCE));
                    announcements = db.announcementDao().getNational();
                    events = db.churchEventDao().getAll();
                    break;
                case ZONAL_ADMIN:
                    long zonalId = session.getZonalId() == null ? -1 : session.getZonalId();
                    stats.add(new Stat(String.valueOf(db.woredaDioceseDao().countByZonalId(zonalId)), "Woreda Dioceses", Kind.WOREDAS));
                    stats.add(new Stat(String.valueOf(db.parishDao().countByZonalId(zonalId)), "Parishes", Kind.PARISHES));
                    stats.add(new Stat(String.valueOf(db.memberDao().countByZonalId(zonalId)), "Members", Kind.MEMBERS));
                    stats.add(new Stat(String.valueOf(db.churchEventDao().countByZonalId(zonalId)), "Events", Kind.EVENTS));
                    announcements = db.announcementDao().getVisible(session.getZonalId(), null, null);
                    events = db.churchEventDao().getByZonalId(zonalId);
                    break;
                case WOREDA_ADMIN:
                    long woredaId = session.getWoredaId() == null ? -1 : session.getWoredaId();
                    stats.add(new Stat(String.valueOf(db.parishDao().countByWoredaId(woredaId)), "Parishes", Kind.PARISHES));
                    stats.add(new Stat(String.valueOf(db.memberDao().countByWoredaId(woredaId)), "Members", Kind.MEMBERS));
                    stats.add(new Stat(String.valueOf(db.churchEventDao().countByWoredaId(woredaId)), "Events", Kind.EVENTS));
                    stats.add(new Stat(String.valueOf(db.attendanceDao().presentForWoredaBetween(
                            woredaId, DateRange.monthStart(), DateRange.monthEnd())), "Monthly Attendance", Kind.MONTHLY_ATTENDANCE));
                    announcements = db.announcementDao().getVisible(
                            session.getZonalId(), session.getWoredaId(), null);
                    events = db.churchEventDao().getByWoredaId(woredaId);
                    break;
                case PARISH_ADMIN:
                    long parishId = session.getParishId() == null ? -1 : session.getParishId();
                    stats.add(new Stat(String.valueOf(db.memberDao().countByParishId(parishId)), "Members", Kind.MEMBERS));
                    stats.add(new Stat(String.valueOf(db.churchEventDao().countByParishId(parishId)), "Events", Kind.EVENTS));
                    stats.add(new Stat(String.valueOf(db.attendanceDao().presentForParishBetween(
                            parishId, DateRange.weekStart(), DateRange.weekEnd())), "Weekly Attendance", Kind.WEEKLY_ATTENDANCE));
                    stats.add(new Stat(String.valueOf(db.attendanceDao().presentForParishBetween(
                            parishId, DateRange.monthStart(), DateRange.monthEnd())), "Monthly Attendance", Kind.MONTHLY_ATTENDANCE));
                    announcements = db.announcementDao().getVisible(
                            session.getZonalId(), session.getWoredaId(), session.getParishId());
                    events = db.churchEventDao().getByParishId(parishId);
                    break;
                default:
                    announcements = db.announcementDao().getVisible(
                            session.getZonalId(), session.getWoredaId(), session.getParishId());
                    stats.add(new Stat(String.valueOf(announcements.size()), "Visible Notices", Kind.NOTICES));
                    if (session.getParishId() != null) {
                        events = db.churchEventDao().getByParishId(session.getParishId());
                        stats.add(new Stat(String.valueOf(events.size()), "Parish Events", Kind.EVENTS));
                    } else {
                        events = new ArrayList<>();
                    }
                    break;
            }

            List<Announcement> topNotices = announcements.size() > 5
                    ? announcements.subList(0, 5)
                    : announcements;
            List<ChurchEvent> topEvents = events.size() > 4 ? events.subList(0, 4) : events;

            List<Stat> finalStats = stats;
            List<Announcement> finalNotices = new ArrayList<>(topNotices);
            List<ChurchEvent> finalEvents = new ArrayList<>(topEvents);
            requireActivity().runOnUiThread(() -> render(finalStats, finalNotices, finalEvents));
        });
    }

    private void render(List<Stat> stats, List<Announcement> announcements, List<ChurchEvent> events) {
        if (!isAdded()) {
            return;
        }
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        statsGrid.removeAllViews();
        int index = 0;
        for (Stat stat : stats) {
            View card = inflater.inflate(R.layout.item_stat_card, statsGrid, false);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(8, 8, 8, 8);
            card.setLayoutParams(params);
            ((TextView) card.findViewById(R.id.statValue)).setText(stat.value);
            ((TextView) card.findViewById(R.id.statLabel)).setText(stat.label);
            card.findViewById(R.id.statAccent).setBackgroundColor(
                    requireContext().getColor(accents[index % accents.length]));
            card.setOnClickListener(v -> openDetails(stat));
            statsGrid.addView(card);
            index++;
        }

        upcomingEvents.removeAllViews();
        if (events.isEmpty()) {
            upcomingEvents.addView(emptyText("No upcoming events"));
        } else {
            for (ChurchEvent event : events) {
                View row = inflater.inflate(R.layout.item_simple_row, upcomingEvents, false);
                ((TextView) row.findViewById(R.id.rowTitle)).setText(event.title);
                ((TextView) row.findViewById(R.id.rowSubtitle)).setText(
                        event.getEventType().getDisplayName() + " · " + event.eventDate + " · " + event.location);
                row.setOnClickListener(v -> showMessage(event.title,
                        event.getEventType().getDisplayName()
                                + "\nDate: " + event.eventDate
                                + "\nLocation: " + event.location
                                + "\n\n" + event.description));
                upcomingEvents.addView(row);
            }
        }

        recentAnnouncements.removeAllViews();
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        if (announcements.isEmpty()) {
            recentAnnouncements.addView(emptyText("No announcements yet"));
        } else {
            for (Announcement item : announcements) {
                View row = inflater.inflate(R.layout.item_simple_row, recentAnnouncements, false);
                ((TextView) row.findViewById(R.id.rowTitle)).setText(item.title);
                ((TextView) row.findViewById(R.id.rowSubtitle)).setText(
                        item.scope + " · " + format.format(new Date(item.createdAt)));
                row.setOnClickListener(v -> showMessage(item.title,
                        item.body + "\n\nScope: " + item.scope + "\nBy: " + item.createdBy));
                recentAnnouncements.addView(row);
            }
        }
    }

    private TextView emptyText(String message) {
        TextView empty = new TextView(requireContext());
        empty.setText(message);
        empty.setTextColor(requireContext().getColor(R.color.eotc_muted));
        empty.setPadding(8, 12, 8, 12);
        return empty;
    }

    private void openDetails(Stat stat) {
        View sheet = LayoutInflater.from(requireContext()).inflate(R.layout.bottom_sheet_detail, null, false);
        TextView title = sheet.findViewById(R.id.sheetTitle);
        TextView subtitle = sheet.findViewById(R.id.sheetSubtitle);
        LinearLayout list = sheet.findViewById(R.id.sheetList);
        title.setText(stat.label);
        subtitle.setText("Loading details…");

        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        dialog.setContentView(sheet);
        dialog.show();

        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<DetailRow> rows = buildDetails(stat.kind);
            requireActivity().runOnUiThread(() -> {
                if (!isAdded()) {
                    return;
                }
                subtitle.setText(rows.size() + " record(s) · tap a row for more");
                list.removeAllViews();
                LayoutInflater inflater = LayoutInflater.from(requireContext());
                if (rows.isEmpty()) {
                    list.addView(emptyText("No records in this category"));
                    return;
                }
                for (DetailRow row : rows) {
                    View item = inflater.inflate(R.layout.item_simple_row, list, false);
                    ((TextView) item.findViewById(R.id.rowTitle)).setText(row.title);
                    ((TextView) item.findViewById(R.id.rowSubtitle)).setText(row.subtitle);
                    item.setOnClickListener(v -> showMessage(row.title, row.body));
                    list.addView(item);
                }
            });
        });
    }

    private List<DetailRow> buildDetails(Kind kind) {
        List<DetailRow> rows = new ArrayList<>();
        UserRole role = session.getRole();
        switch (kind) {
            case ZONES:
                for (ZonalDiocese zone : db.zonalDioceseDao().getAll()) {
                    rows.add(new DetailRow(zone.name, zone.address,
                            "Contact: " + zone.contactInfo
                                    + "\nWoredas: " + db.woredaDioceseDao().countByZonalId(zone.id)
                                    + "\nParishes: " + db.parishDao().countByZonalId(zone.id)
                                    + "\nMembers: " + db.memberDao().countByZonalId(zone.id)));
                }
                break;
            case WOREDAS:
                List<WoredaDiocese> woredas = role == UserRole.ZONAL_ADMIN && session.getZonalId() != null
                        ? db.woredaDioceseDao().getByZonalId(session.getZonalId())
                        : db.woredaDioceseDao().getAll();
                for (WoredaDiocese woreda : woredas) {
                    ZonalDiocese parent = db.zonalDioceseDao().getById(woreda.zonalId);
                    rows.add(new DetailRow(woreda.name,
                            (parent == null ? "" : parent.name) + " · " + woreda.contactInfo,
                            "Contact: " + woreda.contactInfo
                                    + "\nParishes: " + db.parishDao().countByWoredaId(woreda.id)
                                    + "\nMembers: " + db.memberDao().countByWoredaId(woreda.id)));
                }
                break;
            case PARISHES:
                for (Parish parish : scopedParishes()) {
                    WoredaDiocese parent = db.woredaDioceseDao().getById(parish.woredaId);
                    rows.add(new DetailRow(parish.name,
                            parish.address + " · " + parish.priest,
                            "Address: " + parish.address
                                    + "\nPriest: " + parish.priest
                                    + "\nWoreda: " + (parent == null ? "-" : parent.name)
                                    + "\nMembers: " + db.memberDao().countByParishId(parish.id)
                                    + "\nEvents: " + db.churchEventDao().countByParishId(parish.id)));
                }
                break;
            case MEMBERS:
                for (Member member : scopedMembers()) {
                    Parish parish = db.parishDao().getById(member.parishId);
                    rows.add(new DetailRow(member.fullName,
                            member.baptismName + " · " + (parish == null ? "" : parish.name),
                            "Baptism name: " + member.baptismName
                                    + "\nGender: " + member.gender
                                    + "\nDate of birth: " + member.dateOfBirth
                                    + "\nPhone: " + member.phoneNumber
                                    + "\nAddress: " + member.address
                                    + "\nParish: " + (parish == null ? "-" : parish.name)
                                    + "\nFamily ID: " + (member.familyId == null ? "-" : member.familyId)));
                }
                break;
            case EVENTS:
                for (ChurchEvent event : scopedEvents()) {
                    int present = db.attendanceDao().countPresent(event.id);
                    rows.add(new DetailRow(event.title,
                            event.getEventType().getDisplayName() + " · " + event.eventDate,
                            event.getEventType().getDisplayName()
                                    + "\nDate: " + event.eventDate
                                    + "\nLocation: " + event.location
                                    + "\nPresent: " + present
                                    + "\n\n" + event.description));
                }
                break;
            case WEEKLY_ATTENDANCE:
            case MONTHLY_ATTENDANCE:
                String start = kind == Kind.WEEKLY_ATTENDANCE ? DateRange.weekStart() : DateRange.monthStart();
                String end = kind == Kind.WEEKLY_ATTENDANCE ? DateRange.weekEnd() : DateRange.monthEnd();
                for (ChurchEvent event : scopedEvents()) {
                    if (event.eventDate.compareTo(start) < 0 || event.eventDate.compareTo(end) > 0) {
                        continue;
                    }
                    int present = db.attendanceDao().countPresent(event.id);
                    rows.add(new DetailRow(event.title,
                            event.eventDate + " · " + present + " present",
                            event.getEventType().getDisplayName()
                                    + "\nDate: " + event.eventDate
                                    + "\nLocation: " + event.location
                                    + "\nMarked present: " + present
                                    + "\n\n" + event.description));
                }
                break;
            case NOTICES:
                List<Announcement> notices = db.announcementDao().getVisible(
                        session.getZonalId(), session.getWoredaId(), session.getParishId());
                DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
                for (Announcement notice : notices) {
                    rows.add(new DetailRow(notice.title,
                            notice.scope + " · " + format.format(new Date(notice.createdAt)),
                            notice.body + "\n\nBy: " + notice.createdBy));
                }
                break;
        }
        return rows;
    }

    private List<Parish> scopedParishes() {
        UserRole role = session.getRole();
        if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
            List<Parish> parishes = new ArrayList<>();
            for (WoredaDiocese woreda : db.woredaDioceseDao().getByZonalId(session.getZonalId())) {
                parishes.addAll(db.parishDao().getByWoredaId(woreda.id));
            }
            return parishes;
        }
        if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
            return db.parishDao().getByWoredaId(session.getWoredaId());
        }
        if (session.getParishId() != null) {
            List<Parish> parishes = new ArrayList<>();
            Parish parish = db.parishDao().getById(session.getParishId());
            if (parish != null) {
                parishes.add(parish);
            }
            return parishes;
        }
        return db.parishDao().getAll();
    }

    private List<Member> scopedMembers() {
        UserRole role = session.getRole();
        if (role == UserRole.PARISH_ADMIN && session.getParishId() != null) {
            return db.memberDao().getByParishId(session.getParishId());
        }
        if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
            List<Member> members = new ArrayList<>();
            for (Parish parish : db.parishDao().getByWoredaId(session.getWoredaId())) {
                members.addAll(db.memberDao().getByParishId(parish.id));
            }
            return members;
        }
        if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
            List<Member> members = new ArrayList<>();
            for (WoredaDiocese woreda : db.woredaDioceseDao().getByZonalId(session.getZonalId())) {
                for (Parish parish : db.parishDao().getByWoredaId(woreda.id)) {
                    members.addAll(db.memberDao().getByParishId(parish.id));
                }
            }
            return members;
        }
        return db.memberDao().getAll();
    }

    private List<ChurchEvent> scopedEvents() {
        UserRole role = session.getRole();
        if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
            return db.churchEventDao().getByZonalId(session.getZonalId());
        }
        if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
            return db.churchEventDao().getByWoredaId(session.getWoredaId());
        }
        if (session.getParishId() != null && role != UserRole.HOLY_SYNOD_ADMIN) {
            return db.churchEventDao().getByParishId(session.getParishId());
        }
        return db.churchEventDao().getAll();
    }

    private void showMessage(String title, String message) {
        new AlertDialog.Builder(requireContext())
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Close", null)
                .show();
    }

    private static class Stat {
        final String value;
        final String label;
        final Kind kind;

        Stat(String value, String label, Kind kind) {
            this.value = value;
            this.label = label;
            this.kind = kind;
        }
    }

    private static class DetailRow {
        final String title;
        final String subtitle;
        final String body;

        DetailRow(String title, String subtitle, String body) {
            this.title = title;
            this.subtitle = subtitle;
            this.body = body;
        }
    }
}
