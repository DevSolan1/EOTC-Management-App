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
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.data.model.ZonalDiocese;
import com.example.churchmanagementapp.ui.StructureFormActivity;
import com.example.churchmanagementapp.ui.adapter.SimpleRowAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

public class StructureFragment extends Fragment {
    private SessionManager session;
    private AppDatabase db;
    private SimpleRowAdapter adapter;
    private TabLayout tabLayout;
    private MaterialButton btnAdd;
    private TextView textEmpty;
    private int currentTab = 0;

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

        tabLayout = view.findViewById(R.id.tabLayout);
        btnAdd = view.findViewById(R.id.btnAdd);
        textEmpty = view.findViewById(R.id.textEmpty);
        RecyclerView recyclerView = view.findViewById(R.id.recyclerView);

        tabLayout.setVisibility(View.VISIBLE);
        tabLayout.addTab(tabLayout.newTab().setText("Zones"));
        tabLayout.addTab(tabLayout.newTab().setText("Woredas"));
        tabLayout.addTab(tabLayout.newTab().setText("Parishes"));

        adapter = new SimpleRowAdapter(row -> {
            Intent intent = new Intent(requireContext(), StructureFormActivity.class);
            intent.putExtra(StructureFormActivity.EXTRA_TYPE, currentTab);
            intent.putExtra(StructureFormActivity.EXTRA_ID, row.id);
            startActivity(intent);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);

        UserRole role = session.getRole();
        btnAdd.setVisibility(role == UserRole.CHURCH_MEMBER ? View.GONE : View.VISIBLE);
        btnAdd.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), StructureFormActivity.class);
            intent.putExtra(StructureFormActivity.EXTRA_TYPE, currentTab);
            startActivity(intent);
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTab = tab.getPosition();
                updateAddVisibility();
                loadData();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        updateAddVisibility();
        loadData();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (db != null) {
            loadData();
        }
    }

    private void updateAddVisibility() {
        UserRole role = session.getRole();
        boolean canAdd = false;
        if (currentTab == 0) {
            // Only Holy Synod creates Zonal Dioceses
            canAdd = role == UserRole.HOLY_SYNOD_ADMIN;
        } else if (currentTab == 1) {
            // Holy Synod or Zonal Admin create Woreda Dioceses (one level below their own)
            canAdd = role == UserRole.HOLY_SYNOD_ADMIN || role == UserRole.ZONAL_ADMIN;
        } else if (currentTab == 2) {
            // Only Woreda Admin creates Parishes (one level below their own)
            canAdd = role == UserRole.WOREDA_ADMIN;
        }
        btnAdd.setVisibility(canAdd ? View.VISIBLE : View.GONE);
    }

    private void loadData() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<SimpleRowAdapter.Row> rows = new ArrayList<>();
            UserRole role = session.getRole();

            if (currentTab == 0) {
                List<ZonalDiocese> zones = db.zonalDioceseDao().getAll();
                if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
                    ZonalDiocese zone = db.zonalDioceseDao().getById(session.getZonalId());
                    if (zone != null) {
                        rows.add(new SimpleRowAdapter.Row(zone.id, zone.name, zone.address));
                    }
                } else {
                    for (ZonalDiocese zone : zones) {
                        rows.add(new SimpleRowAdapter.Row(zone.id, zone.name,
                                zone.address + " · " + zone.contactInfo));
                    }
                }
            } else if (currentTab == 1) {
                List<WoredaDiocese> woredas;
                if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
                    woredas = db.woredaDioceseDao().getByZonalId(session.getZonalId());
                } else if ((role == UserRole.WOREDA_ADMIN || role == UserRole.PARISH_ADMIN)
                        && session.getWoredaId() != null) {
                    WoredaDiocese one = db.woredaDioceseDao().getById(session.getWoredaId());
                    woredas = new ArrayList<>();
                    if (one != null) {
                        woredas.add(one);
                    }
                } else {
                    woredas = db.woredaDioceseDao().getAll();
                }
                for (WoredaDiocese woreda : woredas) {
                    ZonalDiocese parent = db.zonalDioceseDao().getById(woreda.zonalId);
                    String parentName = parent == null ? "Unknown zone" : parent.name;
                    rows.add(new SimpleRowAdapter.Row(woreda.id, woreda.name,
                            parentName + " · " + woreda.contactInfo));
                }
            } else {
                List<Parish> parishes;
                if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
                    parishes = db.parishDao().getByWoredaId(session.getWoredaId());
                } else if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
                    parishes = new ArrayList<>();
                    for (WoredaDiocese woreda : db.woredaDioceseDao().getByZonalId(session.getZonalId())) {
                        parishes.addAll(db.parishDao().getByWoredaId(woreda.id));
                    }
                } else if (role == UserRole.PARISH_ADMIN && session.getParishId() != null) {
                    Parish one = db.parishDao().getById(session.getParishId());
                    parishes = new ArrayList<>();
                    if (one != null) {
                        parishes.add(one);
                    }
                } else {
                    parishes = db.parishDao().getAll();
                }
                for (Parish parish : parishes) {
                    WoredaDiocese parent = db.woredaDioceseDao().getById(parish.woredaId);
                    String parentName = parent == null ? "Unknown woreda" : parent.name;
                    rows.add(new SimpleRowAdapter.Row(parish.id, parish.name,
                            parentName + " · Priest: " + parish.priest));
                }
            }

            List<SimpleRowAdapter.Row> finalRows = rows;
            requireActivity().runOnUiThread(() -> {
                adapter.submit(finalRows);
                textEmpty.setVisibility(finalRows.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }
}
