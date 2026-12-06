package com.example.churchmanagementapp.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.EventType;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.data.model.ZonalDiocese;
import com.example.churchmanagementapp.util.DateRange;

public class ReportsFragment extends Fragment {
    private SessionManager session;
    private AppDatabase db;
    private TextView reportTitle;
    private TextView reportBody;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reports, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        session = new SessionManager(requireContext());
        db = AppDatabase.getInstance(requireContext());
        reportTitle = view.findViewById(R.id.reportTitle);
        reportBody = view.findViewById(R.id.reportBody);
        loadReport();
    }

    private void loadReport() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            UserRole role = session.getRole();
            String title;
            StringBuilder body = new StringBuilder();

            switch (role) {
                case HOLY_SYNOD_ADMIN:
                    title = "Holy Synod National Report";
                    body.append("Total Zonal Dioceses: ").append(db.zonalDioceseDao().count()).append('\n');
                    body.append("Total Woreda Dioceses: ").append(db.woredaDioceseDao().count()).append('\n');
                    body.append("Total Parishes: ").append(db.parishDao().count()).append('\n');
                    body.append("Total Registered Members: ").append(db.memberDao().count()).append('\n');
                    body.append("Total Events: ").append(db.churchEventDao().count()).append("\n\n");
                    appendAttendance(body, -1, "NATIONAL");
                    body.append("Zonal Summary:\n");
                    for (ZonalDiocese zone : db.zonalDioceseDao().getAll()) {
                        body.append("• ").append(zone.name)
                                .append(" — Woredas: ").append(db.woredaDioceseDao().countByZonalId(zone.id))
                                .append(", Parishes: ").append(db.parishDao().countByZonalId(zone.id))
                                .append(", Members: ").append(db.memberDao().countByZonalId(zone.id))
                                .append('\n');
                    }
                    break;
                case ZONAL_ADMIN:
                    title = "Zonal Diocese Report";
                    long zonalId = session.getZonalId() == null ? -1 : session.getZonalId();
                    ZonalDiocese zone = db.zonalDioceseDao().getById(zonalId);
                    body.append("Zone: ").append(zone == null ? "-" : zone.name).append("\n\n");
                    body.append("Woreda Dioceses: ").append(db.woredaDioceseDao().countByZonalId(zonalId)).append('\n');
                    body.append("Parishes: ").append(db.parishDao().countByZonalId(zonalId)).append('\n');
                    body.append("Members: ").append(db.memberDao().countByZonalId(zonalId)).append('\n');
                    body.append("Events: ").append(db.churchEventDao().countByZonalId(zonalId)).append("\n\n");
                    appendAttendance(body, zonalId, "ZONAL");
                    body.append("Woreda Summaries:\n");
                    for (WoredaDiocese woreda : db.woredaDioceseDao().getByZonalId(zonalId)) {
                        body.append("• ").append(woreda.name)
                                .append(" — Parishes: ").append(db.parishDao().countByWoredaId(woreda.id))
                                .append(", Members: ").append(db.memberDao().countByWoredaId(woreda.id))
                                .append('\n');
                    }
                    break;
                case WOREDA_ADMIN:
                    title = "Woreda Diocese Report";
                    long woredaId = session.getWoredaId() == null ? -1 : session.getWoredaId();
                    WoredaDiocese woreda = db.woredaDioceseDao().getById(woredaId);
                    body.append("Woreda: ").append(woreda == null ? "-" : woreda.name).append("\n\n");
                    body.append("Parishes: ").append(db.parishDao().countByWoredaId(woredaId)).append('\n');
                    body.append("Members: ").append(db.memberDao().countByWoredaId(woredaId)).append('\n');
                    body.append("Events: ").append(db.churchEventDao().countByWoredaId(woredaId)).append("\n\n");
                    appendAttendance(body, woredaId, "WOREDA");
                    body.append("Parish Summaries:\n");
                    for (Parish parish : db.parishDao().getByWoredaId(woredaId)) {
                        body.append("• ").append(parish.name)
                                .append(" — Members: ").append(db.memberDao().countByParishId(parish.id))
                                .append(", Priest: ").append(parish.priest)
                                .append('\n');
                    }
                    break;
                case PARISH_ADMIN:
                default:
                    title = "Parish Report";
                    long parishId = session.getParishId() == null ? -1 : session.getParishId();
                    Parish parish = db.parishDao().getById(parishId);
                    body.append("Parish: ").append(parish == null ? "-" : parish.name).append('\n');
                    if (parish != null) {
                        body.append("Address: ").append(parish.address).append('\n');
                        body.append("Priest: ").append(parish.priest).append('\n');
                    }
                    body.append("Total Members: ").append(db.memberDao().countByParishId(parishId)).append('\n');
                    body.append("Events: ").append(db.churchEventDao().countByParishId(parishId)).append("\n\n");
                    appendAttendance(body, parishId, "PARISH");
                    break;
            }

            String finalTitle = title;
            String finalBody = body.toString();
            requireActivity().runOnUiThread(() -> {
                reportTitle.setText(finalTitle);
                reportBody.setText(finalBody);
            });
        });
    }

    private void appendAttendance(StringBuilder body, long scopeId, String scope) {
        String weekStart = DateRange.weekStart();
        String weekEnd = DateRange.weekEnd();
        String monthStart = DateRange.monthStart();
        String monthEnd = DateRange.monthEnd();

        int weekly;
        int monthly;
        switch (scope) {
            case "PARISH":
                weekly = db.attendanceDao().presentForParishBetween(scopeId, weekStart, weekEnd);
                monthly = db.attendanceDao().presentForParishBetween(scopeId, monthStart, monthEnd);
                break;
            case "WOREDA":
                weekly = db.attendanceDao().presentForWoredaBetween(scopeId, weekStart, weekEnd);
                monthly = db.attendanceDao().presentForWoredaBetween(scopeId, monthStart, monthEnd);
                break;
            case "ZONAL":
                weekly = db.attendanceDao().presentForZonalBetween(scopeId, weekStart, weekEnd);
                monthly = db.attendanceDao().presentForZonalBetween(scopeId, monthStart, monthEnd);
                break;
            default:
                weekly = db.attendanceDao().presentBetween(weekStart, weekEnd);
                monthly = db.attendanceDao().presentBetween(monthStart, monthEnd);
                break;
        }

        body.append("Attendance Report\n");
        body.append("Weekly attendance (").append(weekStart).append(" to ").append(weekEnd)
                .append("): ").append(weekly).append('\n');
        body.append("Monthly attendance (").append(monthStart).append(" to ").append(monthEnd)
                .append("): ").append(monthly).append('\n');
        if ("PARISH".equals(scope)) {
            body.append("Sessions recorded this month: ")
                    .append(db.attendanceDao().eventCountWithAttendanceForParish(scopeId, monthStart, monthEnd))
                    .append('\n');
            body.append("Parish attendance by type this month:\n");
            body.append("• Sunday Services: ").append(db.attendanceDao().presentForParishTypeBetween(
                    scopeId, EventType.SUNDAY_SERVICE.name(), monthStart, monthEnd)).append('\n');
            body.append("• Meetings: ").append(db.attendanceDao().presentForParishTypeBetween(
                    scopeId, EventType.PARISH_MEETING.name(), monthStart, monthEnd)).append('\n');
            body.append("• Trainings: ").append(db.attendanceDao().presentForParishTypeBetween(
                    scopeId, EventType.TRAINING.name(), monthStart, monthEnd)).append('\n');
            body.append("• Youth Programs: ").append(db.attendanceDao().presentForParishTypeBetween(
                    scopeId, EventType.YOUTH_EVENT.name(), monthStart, monthEnd)).append("\n\n");
        } else {
            body.append("National/area attendance by type this month:\n");
            body.append("• Sunday Services: ").append(db.attendanceDao().presentForTypeBetween(
                    EventType.SUNDAY_SERVICE.name(), monthStart, monthEnd)).append('\n');
            body.append("• Meetings: ").append(db.attendanceDao().presentForTypeBetween(
                    EventType.PARISH_MEETING.name(), monthStart, monthEnd)).append('\n');
            body.append("• Trainings: ").append(db.attendanceDao().presentForTypeBetween(
                    EventType.TRAINING.name(), monthStart, monthEnd)).append('\n');
            body.append("• Youth Programs: ").append(db.attendanceDao().presentForTypeBetween(
                    EventType.YOUTH_EVENT.name(), monthStart, monthEnd)).append("\n\n");
        }
    }
}
