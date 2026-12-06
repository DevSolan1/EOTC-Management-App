package com.example.churchmanagementapp.ui;

import android.app.DatePickerDialog;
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
import com.example.churchmanagementapp.data.model.ChurchEvent;
import com.example.churchmanagementapp.data.model.EventType;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.util.DateRange;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class EventFormActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "id";

    private long editId = -1;
    private AppDatabase db;
    private SessionManager session;
    private LinearLayout formContainer;
    private TextInputEditText inputTitle;
    private TextInputEditText inputDate;
    private TextInputEditText inputLocation;
    private TextInputEditText inputDescription;
    private Spinner typeSpinner;
    private Spinner parishSpinner;
    private final List<Long> parishIds = new ArrayList<>();
    private final EventType[] types = EventType.values();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);
        editId = getIntent().getLongExtra(EXTRA_ID, -1);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        formContainer = findViewById(R.id.formContainer);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        toolbar.setTitle(editId > 0 ? "Edit Event" : "Create Event");
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        buildForm();
        loadParishes();
        if (editId > 0) {
            loadExisting();
        }

        btnSave.setOnClickListener(v -> save());
    }

    private void buildForm() {
        inputTitle = addInput("Event Title");
        typeSpinner = addSpinner(typeLabels());
        inputDate = addInput("Date (YYYY-MM-DD)");
        inputDate.setText(DateRange.today());
        inputDate.setFocusable(false);
        inputDate.setOnClickListener(v -> showDatePicker());
        inputLocation = addInput("Location");
        parishSpinner = addSpinner(new ArrayList<>());
        inputDescription = addInput("Description");
        inputDescription.setMinLines(3);
    }

    private List<String> typeLabels() {
        List<String> labels = new ArrayList<>();
        for (EventType type : types) {
            labels.add(type.getDisplayName());
        }
        return labels;
    }

    private TextInputEditText addInput(String hint) {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        layout.setHint(hint);
        layout.setPadding(0, 0, 0, 20);
        TextInputEditText editText = new TextInputEditText(this);
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        layout.addView(editText);
        formContainer.addView(layout);
        return editText;
    }

    private Spinner addSpinner(List<String> values) {
        Spinner spinner = new Spinner(this);
        spinner.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        spinner.setPadding(0, 8, 0, 20);
        spinner.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, values));
        formContainer.addView(spinner);
        return spinner;
    }

    private void showDatePicker() {
        Calendar calendar = Calendar.getInstance();
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            String monthValue = String.format("%02d", month + 1);
            String dayValue = String.format("%02d", dayOfMonth);
            inputDate.setText(year + "-" + monthValue + "-" + dayValue);
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void loadParishes() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<Parish> parishes = visibleParishes();
            List<String> names = new ArrayList<>();
            parishIds.clear();
            names.add("No specific parish");
            parishIds.add(-1L);
            for (Parish parish : parishes) {
                names.add(parish.name);
                parishIds.add(parish.id);
            }
            runOnUiThread(() -> parishSpinner.setAdapter(
                    new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names)));
        });
    }

    private List<Parish> visibleParishes() {
        UserRole role = session.getRole();
        if (role == UserRole.PARISH_ADMIN && session.getParishId() != null) {
            List<Parish> list = new ArrayList<>();
            Parish parish = db.parishDao().getById(session.getParishId());
            if (parish != null) {
                list.add(parish);
            }
            return list;
        }
        if (role == UserRole.WOREDA_ADMIN && session.getWoredaId() != null) {
            return db.parishDao().getByWoredaId(session.getWoredaId());
        }
        if (role == UserRole.ZONAL_ADMIN && session.getZonalId() != null) {
            List<Parish> list = new ArrayList<>();
            for (WoredaDiocese woreda : db.woredaDioceseDao().getByZonalId(session.getZonalId())) {
                list.addAll(db.parishDao().getByWoredaId(woreda.id));
            }
            return list;
        }
        return db.parishDao().getAll();
    }

    private void loadExisting() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            ChurchEvent event = db.churchEventDao().getById(editId);
            if (event == null) {
                return;
            }
            runOnUiThread(() -> {
                inputTitle.setText(event.title);
                inputDate.setText(event.eventDate);
                inputLocation.setText(event.location);
                inputDescription.setText(event.description);
                for (int i = 0; i < types.length; i++) {
                    if (types[i].name().equals(event.eventType)) {
                        typeSpinner.setSelection(i);
                        break;
                    }
                }
                parishSpinner.post(() -> {
                    int index = parishIds.indexOf(event.parishId == null ? -1L : event.parishId);
                    if (index >= 0) {
                        parishSpinner.setSelection(index);
                    }
                });
            });
        });
    }

    private void save() {
        String title = textOf(inputTitle);
        String date = textOf(inputDate);
        if (title.isEmpty() || date.isEmpty()) {
            Toast.makeText(this, "Title and date are required", Toast.LENGTH_SHORT).show();
            return;
        }
        EventType type = types[typeSpinner.getSelectedItemPosition()];

        Long selectedParishId = null;
        if (!parishIds.isEmpty()) {
            long sel = parishIds.get(parishSpinner.getSelectedItemPosition());
            if (sel > 0) selectedParishId = sel;
        }

        // Parish Admin always publishes to their own parish only
        UserRole role = session.getRole();
        if (role == UserRole.PARISH_ADMIN) {
            selectedParishId = session.getParishId();
        }

        Long capturedParishId = selectedParishId;
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Long zonalId  = session.getZonalId();
            Long woredaId = session.getWoredaId();
            Long parishId = capturedParishId;

            if (role == UserRole.PARISH_ADMIN && parishId != null) {
                Parish parish = db.parishDao().getById(parishId);
                if (parish != null) {
                    woredaId = parish.woredaId;
                    WoredaDiocese woreda = db.woredaDioceseDao().getById(parish.woredaId);
                    if (woreda != null) zonalId = woreda.zonalId;
                }
            } else if (role == UserRole.WOREDA_ADMIN) {
                parishId = null; // woreda-level event, no parish
            } else if (role == UserRole.ZONAL_ADMIN) {
                woredaId = null;
                parishId = null; // zonal-level event
            } else if (role == UserRole.HOLY_SYNOD_ADMIN) {
                if (parishId != null) {
                    Parish parish = db.parishDao().getById(parishId);
                    if (parish != null) {
                        woredaId = parish.woredaId;
                        WoredaDiocese woreda = db.woredaDioceseDao().getById(parish.woredaId);
                        if (woreda != null) zonalId = woreda.zonalId;
                    } else {
                        parishId = null;
                    }
                } else {
                    zonalId  = null; // national event
                    woredaId = null;
                }
            }

            if (editId > 0) {
                ChurchEvent event = db.churchEventDao().getById(editId);
                event.title       = title;
                event.eventType   = type.name();
                event.eventDate   = date;
                event.location    = textOf(inputLocation);
                event.description = textOf(inputDescription);
                event.zonalId     = zonalId;
                event.woredaId    = woredaId;
                event.parishId    = parishId;
                db.churchEventDao().update(event);
            } else {
                db.churchEventDao().insert(new ChurchEvent(
                        title, type.name(), date,
                        textOf(inputLocation), textOf(inputDescription),
                        zonalId, woredaId, parishId,
                        session.getFullName()
                ));
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Event saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
