package com.example.churchmanagementapp.ui;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.data.model.ZonalDiocese;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

public class StructureFormActivity extends AppCompatActivity {
    public static final String EXTRA_TYPE = "type";
    public static final String EXTRA_ID = "id";

    private int type;
    private long editId = -1;
    private AppDatabase db;
    private SessionManager session;
    private LinearLayout formContainer;
    private TextInputEditText inputName;
    private TextInputEditText inputContact;
    private TextInputEditText inputAddress;
    private TextInputEditText inputPriest;
    private Spinner parentSpinner;
    private final List<Long> parentIds = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);
        type = getIntent().getIntExtra(EXTRA_TYPE, 0);
        editId = getIntent().getLongExtra(EXTRA_ID, -1);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        formContainer = findViewById(R.id.formContainer);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        String title = type == 0 ? "Zonal Diocese" : type == 1 ? "Woreda Diocese" : "Parish";
        toolbar.setTitle(editId > 0 ? "Edit " + title : "Add " + title);
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        buildForm();
        if (editId > 0) {
            loadExisting();
        }

        btnSave.setOnClickListener(v -> save());
    }

    private void buildForm() {
        inputName = addInput("Name");
        if (type == 0) {
            inputContact = addInput("Contact Information");
            inputAddress = addInput("Address");
        } else if (type == 1) {
            parentSpinner = addParentSpinner("Parent Zonal Diocese");
            inputContact = addInput("Contact Information");
            loadZonalParents();
        } else {
            parentSpinner = addParentSpinner("Parent Woreda Diocese");
            inputAddress = addInput("Address");
            inputPriest = addInput("Priest");
            loadWoredaParents();
        }
    }

    private TextInputEditText addInput(String hint) {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        layout.setHint(hint);
        layout.setPadding(0, 0, 0, 24);

        TextInputEditText editText = new TextInputEditText(this);
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        layout.addView(editText);
        formContainer.addView(layout);
        return editText;
    }

    private Spinner addParentSpinner(String label) {
        TextInputLayout dummy = new TextInputLayout(this);
        dummy.setHint(label);
        // Label via a simple approach: use spinner below a hint TextInputLayout wrapper is awkward;
        // add spinner directly with content description.
        Spinner spinner = new Spinner(this);
        spinner.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        spinner.setPadding(0, 16, 0, 24);
        spinner.setContentDescription(label);
        formContainer.addView(spinner);
        return spinner;
    }

    private void loadZonalParents() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<ZonalDiocese> zones;
            if (session.getRole() == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
                zones = new ArrayList<>();
                ZonalDiocese zone = db.zonalDioceseDao().getById(session.getZonalId());
                if (zone != null) {
                    zones.add(zone);
                }
            } else {
                zones = db.zonalDioceseDao().getAll();
            }
            List<String> names = new ArrayList<>();
            parentIds.clear();
            for (ZonalDiocese zone : zones) {
                names.add(zone.name);
                parentIds.add(zone.id);
            }
            runOnUiThread(() -> parentSpinner.setAdapter(
                    new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names)));
        });
    }

    private void loadWoredaParents() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<WoredaDiocese> woredas;
            UserRole role = session.getRole();
            if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
                woredas = new ArrayList<>();
                WoredaDiocese one = db.woredaDioceseDao().getById(session.getWoredaId());
                if (one != null) {
                    woredas.add(one);
                }
            } else if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
                woredas = db.woredaDioceseDao().getByZonalId(session.getZonalId());
            } else {
                woredas = db.woredaDioceseDao().getAll();
            }
            List<String> names = new ArrayList<>();
            parentIds.clear();
            for (WoredaDiocese woreda : woredas) {
                names.add(woreda.name);
                parentIds.add(woreda.id);
            }
            runOnUiThread(() -> parentSpinner.setAdapter(
                    new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names)));
        });
    }

    private void loadExisting() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            if (type == 0) {
                ZonalDiocese item = db.zonalDioceseDao().getById(editId);
                if (item == null) {
                    return;
                }
                runOnUiThread(() -> {
                    inputName.setText(item.name);
                    inputContact.setText(item.contactInfo);
                    inputAddress.setText(item.address);
                });
            } else if (type == 1) {
                WoredaDiocese item = db.woredaDioceseDao().getById(editId);
                if (item == null) {
                    return;
                }
                runOnUiThread(() -> {
                    inputName.setText(item.name);
                    inputContact.setText(item.contactInfo);
                    selectParent(item.zonalId);
                });
            } else {
                Parish item = db.parishDao().getById(editId);
                if (item == null) {
                    return;
                }
                runOnUiThread(() -> {
                    inputName.setText(item.name);
                    inputAddress.setText(item.address);
                    inputPriest.setText(item.priest);
                    selectParent(item.woredaId);
                });
            }
        });
    }

    private void selectParent(long parentId) {
        parentSpinner.post(() -> {
            int index = parentIds.indexOf(parentId);
            if (index >= 0) {
                parentSpinner.setSelection(index);
            }
        });
    }

    private void save() {
        String name = textOf(inputName);
        if (name.isEmpty()) {
            Toast.makeText(this, "Name is required", Toast.LENGTH_SHORT).show();
            return;
        }

        AppDatabase.DB_EXECUTOR.execute(() -> {
            if (type == 0) {
                if (editId > 0) {
                    ZonalDiocese item = db.zonalDioceseDao().getById(editId);
                    item.name = name;
                    item.contactInfo = textOf(inputContact);
                    item.address = textOf(inputAddress);
                    db.zonalDioceseDao().update(item);
                } else {
                    db.zonalDioceseDao().insert(new ZonalDiocese(
                            name, textOf(inputContact), textOf(inputAddress)));
                }
            } else if (type == 1) {
                if (parentIds.isEmpty()) {
                    runOnUiThread(() -> Toast.makeText(this, "No parent zone available", Toast.LENGTH_SHORT).show());
                    return;
                }
                long zonalId = parentIds.get(parentSpinner.getSelectedItemPosition());
                if (editId > 0) {
                    WoredaDiocese item = db.woredaDioceseDao().getById(editId);
                    item.name = name;
                    item.zonalId = zonalId;
                    item.contactInfo = textOf(inputContact);
                    db.woredaDioceseDao().update(item);
                } else {
                    db.woredaDioceseDao().insert(new WoredaDiocese(name, zonalId, textOf(inputContact)));
                }
            } else {
                if (parentIds.isEmpty()) {
                    runOnUiThread(() -> Toast.makeText(this, "No parent woreda available", Toast.LENGTH_SHORT).show());
                    return;
                }
                long woredaId = parentIds.get(parentSpinner.getSelectedItemPosition());
                if (editId > 0) {
                    Parish item = db.parishDao().getById(editId);
                    item.name = name;
                    item.address = textOf(inputAddress);
                    item.priest = textOf(inputPriest);
                    item.woredaId = woredaId;
                    db.parishDao().update(item);
                } else {
                    db.parishDao().insert(new Parish(
                            name, textOf(inputAddress), textOf(inputPriest), woredaId));
                }
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private String textOf(TextInputEditText editText) {
        if (editText == null || editText.getText() == null) {
            return "";
        }
        return editText.getText().toString().trim();
    }
}
