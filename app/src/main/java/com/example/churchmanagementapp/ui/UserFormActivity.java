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
import com.example.churchmanagementapp.data.model.User;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.data.model.WoredaDiocese;
import com.example.churchmanagementapp.data.model.ZonalDiocese;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates an account for the level directly below the current user:
 *   Holy Synod  → creates Zonal Admin (assigns to a Zonal Diocese)
 *   Zonal Admin → creates Woreda Admin (assigns to a Woreda in their zone)
 *   Woreda Admin→ creates Parish Admin (assigns to a Parish in their woreda)
 *
 * Parish Admins cannot create accounts (Church Member self-registration is out of scope).
 */
public class UserFormActivity extends AppCompatActivity {

    private AppDatabase db;
    private SessionManager session;
    private LinearLayout formContainer;
    private TextInputEditText inputFullName;
    private TextInputEditText inputUsername;
    private TextInputEditText inputPassword;
    private Spinner scopeSpinner;
    private final List<Long> scopeIds = new ArrayList<>();
    private UserRole createsRole;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        formContainer = findViewById(R.id.formContainer);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        // Determine what role this user creates
        createsRole = roleToCreate(session.getRole());
        if (createsRole == null) {
            Toast.makeText(this, "You are not permitted to create accounts", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        toolbar.setTitle("Create " + createsRole.getDisplayName());
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        buildForm();
        loadScopeOptions();

        btnSave.setText("Create Account");
        btnSave.setOnClickListener(v -> save());
    }

    /** Each role creates the level directly below them. */
    private UserRole roleToCreate(UserRole myRole) {
        switch (myRole) {
            case HOLY_SYNOD_ADMIN: return UserRole.ZONAL_ADMIN;
            case ZONAL_ADMIN:      return UserRole.WOREDA_ADMIN;
            case WOREDA_ADMIN:     return UserRole.PARISH_ADMIN;
            default:               return null;
        }
    }

    private void buildForm() {
        inputFullName = addInput("Full Name");
        inputUsername = addInput("Username");
        inputPassword = addInput("Password");
        inputPassword.setInputType(
                android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);

        // Spinner label depends on what scope we're assigning
        String spinnerLabel = scopeSpinnerLabel();
        scopeSpinner = addSpinner(spinnerLabel);
    }

    private String scopeSpinnerLabel() {
        switch (createsRole) {
            case ZONAL_ADMIN:   return "Assign to Zonal Diocese";
            case WOREDA_ADMIN:  return "Assign to Woreda Diocese";
            default:            return "Assign to Parish";
        }
    }

    private void loadScopeOptions() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<String> names = new ArrayList<>();
            scopeIds.clear();

            switch (createsRole) {
                case ZONAL_ADMIN:
                    for (ZonalDiocese z : db.zonalDioceseDao().getAll()) {
                        names.add(z.name);
                        scopeIds.add(z.id);
                    }
                    break;
                case WOREDA_ADMIN:
                    // Zonal Admin can only assign within their own zone
                    if (session.getZonalId() != null) {
                        for (WoredaDiocese w : db.woredaDioceseDao().getByZonalId(session.getZonalId())) {
                            names.add(w.name);
                            scopeIds.add(w.id);
                        }
                    }
                    break;
                case PARISH_ADMIN:
                    // Woreda Admin can only assign within their own woreda
                    if (session.getWoredaId() != null) {
                        for (Parish p : db.parishDao().getByWoredaId(session.getWoredaId())) {
                            names.add(p.name);
                            scopeIds.add(p.id);
                        }
                    }
                    break;
            }

            runOnUiThread(() -> scopeSpinner.setAdapter(
                    new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names)));
        });
    }

    private void save() {
        String fullName  = textOf(inputFullName);
        String username  = textOf(inputUsername);
        String password  = textOf(inputPassword);

        if (fullName.isEmpty() || username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
            return;
        }
        if (scopeIds.isEmpty()) {
            Toast.makeText(this, "No scope unit available to assign", Toast.LENGTH_SHORT).show();
            return;
        }

        long selectedScopeId = scopeIds.get(scopeSpinner.getSelectedItemPosition());

        AppDatabase.DB_EXECUTOR.execute(() -> {
            // Username must be unique
            if (db.userDao().getByUsername(username) != null) {
                runOnUiThread(() ->
                        Toast.makeText(this, "Username already taken", Toast.LENGTH_SHORT).show());
                return;
            }

            Long zonalId  = null;
            Long woredaId = null;
            Long parishId = null;

            switch (createsRole) {
                case ZONAL_ADMIN:
                    zonalId = selectedScopeId;
                    break;
                case WOREDA_ADMIN:
                    woredaId = selectedScopeId;
                    zonalId  = session.getZonalId(); // inherit parent
                    break;
                case PARISH_ADMIN:
                    parishId = selectedScopeId;
                    woredaId = session.getWoredaId();
                    zonalId  = session.getZonalId();
                    break;
            }

            db.userDao().insert(new User(
                    username, password, fullName,
                    createsRole.name(),
                    zonalId, woredaId, parishId, null
            ));

            runOnUiThread(() -> {
                Toast.makeText(this, "Account created for " + fullName, Toast.LENGTH_SHORT).show();
                finish();
            });
        });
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

    private Spinner addSpinner(String label) {
        Spinner spinner = new Spinner(this);
        spinner.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        spinner.setPadding(0, 8, 0, 20);
        spinner.setContentDescription(label);
        formContainer.addView(spinner);
        return spinner;
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
