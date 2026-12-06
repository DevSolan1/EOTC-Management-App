package com.example.churchmanagementapp.ui.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.example.churchmanagementapp.data.model.AuditLog;
import com.example.churchmanagementapp.data.model.Member;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.ui.MemberFormActivity;
import com.example.churchmanagementapp.ui.adapter.SimpleRowAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class MembersFragment extends Fragment {
    private SessionManager session;
    private AppDatabase db;
    private SimpleRowAdapter adapter;
    private TextView textEmpty;
    private String query = "";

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

        TextInputLayout searchLayout = view.findViewById(R.id.searchLayout);
        TextInputEditText inputSearch = view.findViewById(R.id.inputSearch);
        MaterialButton btnAdd = view.findViewById(R.id.btnAdd);
        textEmpty = view.findViewById(R.id.textEmpty);
        RecyclerView recyclerView = view.findViewById(R.id.recyclerView);

        UserRole role = session.getRole();

        // Only Parish Admin adds/edits members
        boolean canAdd = role == UserRole.PARISH_ADMIN;
        btnAdd.setVisibility(canAdd ? View.VISIBLE : View.GONE);
        btnAdd.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), MemberFormActivity.class)));

        if (role == UserRole.PARISH_ADMIN) {
            // Parish Admin sees full details and can search
            searchLayout.setVisibility(View.VISIBLE);
            adapter = new SimpleRowAdapter(row -> {
                // Log Holy Synod access — not applicable here, but reuse same handler
                Intent intent = new Intent(requireContext(), MemberFormActivity.class);
                intent.putExtra(MemberFormActivity.EXTRA_ID, row.id);
                startActivity(intent);
            });
        } else if (role == UserRole.HOLY_SYNOD_ADMIN) {
            // Holy Synod can view full details, but every view is logged
            searchLayout.setVisibility(View.VISIBLE);
            adapter = new SimpleRowAdapter(row ->
                    AppDatabase.DB_EXECUTOR.execute(() -> {
                        Member member = db.memberDao().getById(row.id);
                        // Log the view access
                        db.auditLogDao().insert(new AuditLog(
                                "VIEW_MEMBER",
                                session.getFullName(),
                                "Member",
                                row.id,
                                System.currentTimeMillis()
                        ));
                        if (member == null) return;
                        Parish parish = db.parishDao().getById(member.parishId);
                        String info = "Baptism Name: " + member.baptismName
                                + "\nGender: " + member.gender
                                + "\nDOB: " + member.dateOfBirth
                                + "\nPhone: " + member.phoneNumber
                                + "\nAddress: " + member.address
                                + "\nParish: " + (parish == null ? "Unknown" : parish.name);
                        requireActivity().runOnUiThread(() ->
                                new AlertDialog.Builder(requireContext())
                                        .setTitle(member.fullName)
                                        .setMessage(info)
                                        .setPositiveButton("OK", null)
                                        .show());
                    }));
        } else {
            // Zonal / Woreda admins: no search, no detail tap — counts only per parish
            searchLayout.setVisibility(View.GONE);
            adapter = new SimpleRowAdapter(null); // row items are read-only counts
        }

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        if (role == UserRole.PARISH_ADMIN || role == UserRole.HOLY_SYNOD_ADMIN) {
            inputSearch.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                    query = s == null ? "" : s.toString().trim();
                    loadMembers();
                }
                @Override public void afterTextChanged(Editable s) {}
            });
        }

        loadMembers();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) loadMembers();
    }

    private void loadMembers() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            UserRole role = session.getRole();
            List<SimpleRowAdapter.Row> rows = new ArrayList<>();

            if (role == UserRole.PARISH_ADMIN && session.getParishId() != null) {
                // Full list for their own parish
                List<Member> members = query.isEmpty()
                        ? db.memberDao().getByParishId(session.getParishId())
                        : db.memberDao().searchInParish(session.getParishId(), query);
                for (Member m : members) {
                    Parish parish = db.parishDao().getById(m.parishId);
                    rows.add(new SimpleRowAdapter.Row(
                            m.id,
                            m.fullName + " (" + m.baptismName + ")",
                            (parish == null ? "Unknown" : parish.name) + " · " + m.phoneNumber));
                }

            } else if (role == UserRole.HOLY_SYNOD_ADMIN) {
                // Full list for all; each tap is audit-logged
                List<Member> members = query.isEmpty()
                        ? db.memberDao().getAll()
                        : db.memberDao().search(query);
                for (Member m : members) {
                    Parish parish = db.parishDao().getById(m.parishId);
                    rows.add(new SimpleRowAdapter.Row(
                            m.id,
                            m.fullName + " (" + m.baptismName + ")",
                            (parish == null ? "Unknown" : parish.name)));
                }

            } else if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
                // Counts per parish — no personal details
                List<Parish> parishes = db.parishDao().getByWoredaId(session.getWoredaId());
                for (Parish p : parishes) {
                    int count = db.memberDao().countByParishId(p.id);
                    rows.add(new SimpleRowAdapter.Row(p.id, p.name, count + " registered members"));
                }

            } else if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
                // Counts per woreda — no personal details
                List<WoredaDiocese> woredas =
                        db.woredaDioceseDao().getByZonalId(session.getZonalId());
                for (WoredaDiocese w : woredas) {
                    int count = db.memberDao().countByWoredaId(w.id);
                    rows.add(new SimpleRowAdapter.Row(w.id, w.name, count + " members across parishes"));
                }
            }

            requireActivity().runOnUiThread(() -> {
                adapter.submit(rows);
                textEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }
}
