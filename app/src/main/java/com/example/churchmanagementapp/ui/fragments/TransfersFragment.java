package com.example.churchmanagementapp.ui.fragments;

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
import com.example.churchmanagementapp.data.model.Member;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.TransferRequest;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.ui.adapter.SimpleRowAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Transfers screen.
 *
 * Parish Admin  — sees outgoing requests from their parish; can request a new transfer.
 * Woreda Admin  — sees pending requests where BOTH parishes are in their woreda; approves/rejects.
 * Zonal Admin   — sees pending requests where both parishes are in their zone (cross-woreda); approves/rejects.
 * Holy Synod    — sees all remaining pending (cross-zone); approves/rejects.
 *
 * The "lowest level that contains both parishes" approves first; once approved the
 * member's parishId is updated automatically.
 */
public class TransfersFragment extends Fragment {
    private SessionManager session;
    private AppDatabase db;
    private SimpleRowAdapter adapter;
    private TextView textEmpty;
    private int currentTab = 0; // 0 = Pending approvals, 1 = My requests (Parish Admin only)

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

        UserRole role = session.getRole();

        // Only Parish Admin initiates transfers
        if (role == UserRole.PARISH_ADMIN) {
            btnAdd.setVisibility(View.VISIBLE);
            btnAdd.setText("Request Transfer");
            btnAdd.setOnClickListener(v -> showRequestTransferDialog());

            tabLayout.setVisibility(View.VISIBLE);
            tabLayout.addTab(tabLayout.newTab().setText("To Approve"));
            tabLayout.addTab(tabLayout.newTab().setText("My Requests"));
            tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
                @Override public void onTabSelected(TabLayout.Tab tab) {
                    currentTab = tab.getPosition();
                    loadTransfers();
                }
                @Override public void onTabUnselected(TabLayout.Tab tab) {}
                @Override public void onTabReselected(TabLayout.Tab tab) {}
            });
        } else {
            btnAdd.setVisibility(View.GONE);
        }

        adapter = new SimpleRowAdapter(row -> onTransferClicked(row.id));
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        loadTransfers();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) loadTransfers();
    }

    // ─── Load ────────────────────────────────────────────────────────────────

    private void loadTransfers() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            UserRole role = session.getRole();
            List<TransferRequest> requests;

            if (role == UserRole.PARISH_ADMIN && session.getParishId() != null) {
                if (currentTab == 1) {
                    // My requests (outgoing from my parish)
                    requests = db.transferRequestDao().getPendingForParish(session.getParishId());
                } else {
                    // Incoming to my parish needing acceptance (same-woreda approvals this parish receives)
                    requests = pendingForApproval(role);
                }
            } else {
                requests = pendingForApproval(role);
            }

            DateFormat fmt = DateFormat.getDateInstance(DateFormat.MEDIUM);
            List<SimpleRowAdapter.Row> rows = new ArrayList<>();
            for (TransferRequest r : requests) {
                Member member = db.memberDao().getById(r.memberId);
                Parish from = db.parishDao().getById(r.fromParishId);
                Parish to = db.parishDao().getById(r.toParishId);
                String memberName = member == null ? "Unknown" : member.fullName;
                String fromName = from == null ? "?" : from.name;
                String toName = to == null ? "?" : to.name;
                rows.add(new SimpleRowAdapter.Row(
                        r.id,
                        memberName + "  [" + r.status + "]",
                        fromName + " → " + toName
                                + " · " + fmt.format(new Date(r.createdAt))));
            }

            requireActivity().runOnUiThread(() -> {
                adapter.submit(rows);
                textEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
                if (rows.isEmpty()) {
                    textEmpty.setText("No transfer requests");
                }
            });
        });
    }

    /**
     * Returns the pending requests this role is responsible for approving.
     * Only requests that cross outside a lower scope bubble up to the next level.
     */
    private List<TransferRequest> pendingForApproval(UserRole role) {
        switch (role) {
            case HOLY_SYNOD_ADMIN:
                return db.transferRequestDao().getAllPending();
            case ZONAL_ADMIN:
                return session.getZonalId() != null
                        ? db.transferRequestDao().getPendingWithinZone(session.getZonalId())
                        : new ArrayList<>();
            case WOREDA_ADMIN:
                return session.getWoredaId() != null
                        ? db.transferRequestDao().getPendingWithinWoreda(session.getWoredaId())
                        : new ArrayList<>();
            case PARISH_ADMIN:
                // Parish admins only see same-woreda pending requests they need to approve
                // (transfers INTO their parish from within the same woreda)
                return session.getWoredaId() != null
                        ? db.transferRequestDao().getPendingWithinWoreda(session.getWoredaId())
                        : new ArrayList<>();
            default:
                return new ArrayList<>();
        }
    }

    // ─── Request new transfer ────────────────────────────────────────────────

    private void showRequestTransferDialog() {
        if (session.getParishId() == null) return;

        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<Member> members = db.memberDao().getByParishId(session.getParishId());
            List<Parish> allParishes = db.parishDao().getAll();
            // Remove current parish from destination list
            List<Parish> destinations = new ArrayList<>();
            for (Parish p : allParishes) {
                if (p.id != session.getParishId()) destinations.add(p);
            }

            if (members.isEmpty()) {
                requireActivity().runOnUiThread(() ->
                        new AlertDialog.Builder(requireContext())
                                .setTitle("No Members")
                                .setMessage("Your parish has no registered members to transfer.")
                                .setPositiveButton("OK", null).show());
                return;
            }

            String[] memberNames = new String[members.size()];
            for (int i = 0; i < members.size(); i++) memberNames[i] = members.get(i).fullName;

            String[] destNames = new String[destinations.size()];
            for (int i = 0; i < destinations.size(); i++) destNames[i] = destinations.get(i).name;

            final int[] selectedMember = {0};
            final int[] selectedDest = {0};

            requireActivity().runOnUiThread(() ->
                    new AlertDialog.Builder(requireContext())
                            .setTitle("Select Member")
                            .setSingleChoiceItems(memberNames, 0, (d, w) -> selectedMember[0] = w)
                            .setPositiveButton("Next", (d, w) ->
                                    new AlertDialog.Builder(requireContext())
                                            .setTitle("Select Destination Parish")
                                            .setSingleChoiceItems(destNames, 0, (d2, w2) -> selectedDest[0] = w2)
                                            .setPositiveButton("Submit", (d2, w2) -> {
                                                Member m = members.get(selectedMember[0]);
                                                Parish dest = destinations.get(selectedDest[0]);
                                                submitTransferRequest(m, dest);
                                            })
                                            .setNegativeButton("Cancel", null)
                                            .show())
                            .setNegativeButton("Cancel", null)
                            .show());
        });
    }

    private void submitTransferRequest(Member member, Parish destination) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            // Check for an existing pending request for this member
            List<TransferRequest> existing = db.transferRequestDao().getForMember(member.id);
            for (TransferRequest r : existing) {
                if ("PENDING".equals(r.status)) {
                    requireActivity().runOnUiThread(() ->
                            new AlertDialog.Builder(requireContext())
                                    .setTitle("Already Pending")
                                    .setMessage("A transfer request for this member is already pending.")
                                    .setPositiveButton("OK", null).show());
                    return;
                }
            }

            long now = System.currentTimeMillis();
            db.transferRequestDao().insert(new TransferRequest(
                    member.id,
                    member.parishId,
                    destination.id,
                    session.getFullName(),
                    "PENDING",
                    now, now
            ));
            requireActivity().runOnUiThread(() -> {
                android.widget.Toast.makeText(requireContext(),
                        "Transfer request submitted", android.widget.Toast.LENGTH_SHORT).show();
                loadTransfers();
            });
        });
    }

    // ─── Approve / Reject ────────────────────────────────────────────────────

    private void onTransferClicked(long requestId) {
        UserRole role = session.getRole();

        AppDatabase.DB_EXECUTOR.execute(() -> {
            TransferRequest request = db.transferRequestDao().getById(requestId);
            if (request == null) return;

            Member member = db.memberDao().getById(request.memberId);
            Parish from = db.parishDao().getById(request.fromParishId);
            Parish to = db.parishDao().getById(request.toParishId);

            String memberName = member == null ? "Unknown" : member.fullName;
            String fromName = from == null ? "?" : from.name;
            String toName = to == null ? "?" : to.name;
            String details = "Member: " + memberName
                    + "\nFrom: " + fromName
                    + "\nTo: " + toName
                    + "\nRequested by: " + request.requestedBy
                    + "\nStatus: " + request.status;

            // Can only approve/reject PENDING requests, and only the right approver
            boolean canDecide = "PENDING".equals(request.status) && isApprover(role, request, from, to);

            requireActivity().runOnUiThread(() -> {
                AlertDialog.Builder builder = new AlertDialog.Builder(requireContext())
                        .setTitle("Transfer Request")
                        .setMessage(details);

                if (canDecide) {
                    builder.setPositiveButton("Approve", (d, w) -> processDecision(request, member, to, true));
                    builder.setNegativeButton("Reject", (d, w) -> processDecision(request, member, to, false));
                    builder.setNeutralButton("Close", null);
                } else {
                    builder.setPositiveButton("OK", null);
                }
                builder.show();
            });
        });
    }

    /**
     * Returns true if the current user is the correct approver for this request.
     * The lowest level that contains both parishes approves it.
     */
    private boolean isApprover(UserRole role, TransferRequest request, Parish from, Parish to) {
        if (from == null || to == null) return role == UserRole.HOLY_SYNOD_ADMIN;

        switch (role) {
            case PARISH_ADMIN:
                // Parish admin approves same-woreda transfers (they are just notified)
                return session.getWoredaId() != null
                        && from.woredaId == session.getWoredaId()
                        && to.woredaId == session.getWoredaId();
            case WOREDA_ADMIN:
                return session.getWoredaId() != null
                        && from.woredaId == to.woredaId
                        && from.woredaId == session.getWoredaId();
            case ZONAL_ADMIN:
                // Both parishes in the same zone but different woredas
                if (session.getZonalId() == null) return false;
                Parish fromResolved = db.parishDao().getById(request.fromParishId);
                Parish toResolved   = db.parishDao().getById(request.toParishId);
                if (fromResolved == null || toResolved == null) return false;
                // Get woreda zone ids
                com.example.churchmanagementapp.data.model.WoredaDiocese wFrom =
                        db.woredaDioceseDao().getById(fromResolved.woredaId);
                com.example.churchmanagementapp.data.model.WoredaDiocese wTo =
                        db.woredaDioceseDao().getById(toResolved.woredaId);
                return wFrom != null && wTo != null
                        && wFrom.zonalId == session.getZonalId()
                        && wTo.zonalId == session.getZonalId();
            case HOLY_SYNOD_ADMIN:
                return true;
            default:
                return false;
        }
    }

    private void processDecision(TransferRequest request, Member member, Parish destination, boolean approve) {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            long now = System.currentTimeMillis();
            request.status = approve ? "APPROVED" : "REJECTED";
            request.updatedAt = now;
            db.transferRequestDao().update(request);

            if (approve && member != null && destination != null) {
                member.parishId = destination.id;
                db.memberDao().update(member);
            }

            String msg = approve ? "Transfer approved" : "Transfer rejected";
            requireActivity().runOnUiThread(() -> {
                android.widget.Toast.makeText(requireContext(), msg,
                        android.widget.Toast.LENGTH_SHORT).show();
                loadTransfers();
            });
        });
    }
}
