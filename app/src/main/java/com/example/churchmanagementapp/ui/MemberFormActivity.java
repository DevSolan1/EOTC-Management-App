package com.example.churchmanagementapp.ui;

import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.Member;
import com.example.churchmanagementapp.data.model.Parish;
import com.example.churchmanagementapp.data.model.UserRole;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MemberFormActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "id";

    private long editId = -1;
    private AppDatabase db;
    private SessionManager session;
    private LinearLayout formContainer;
    private TextInputEditText inputFullName;
    private TextInputEditText inputBaptismName;
    private TextInputEditText inputDob;
    private TextInputEditText inputPhone;
    private TextInputEditText inputAddress;
    private TextInputEditText inputFamilyId;
    private Spinner genderSpinner;
    private Spinner parishSpinner;
    private final List<Long> parishIds = new ArrayList<>();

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

        boolean memberSelfEdit = session.getRole() == UserRole.CHURCH_MEMBER;
        boolean canEdit = session.getRole() == UserRole.PARISH_ADMIN || memberSelfEdit;

        toolbar.setTitle(memberSelfEdit ? "My Profile"
                : (editId > 0 ? "Edit Member" : "Add Member"));
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        buildForm();
        loadParishes();
        if (editId > 0 || (memberSelfEdit && session.getMemberId() != null)) {
            if (memberSelfEdit && session.getMemberId() != null) {
                editId = session.getMemberId();
            }
            loadExisting();
        }

        if (memberSelfEdit) {
            parishSpinner.setEnabled(false);
        }

        // Zonal/Woreda admins reach this screen in read-only mode (audit view)
        if (!canEdit) {
            setFormReadOnly();
            btnSave.setVisibility(View.GONE);
        } else {
            btnSave.setOnClickListener(v -> save());
        }
    }

    private void buildForm() {
        inputFullName = addInput("Full Name");
        inputBaptismName = addInput("Baptism Name");
        genderSpinner = addSpinner(Arrays.asList("MALE", "FEMALE"));
        inputDob = addInput("Date of Birth (YYYY-MM-DD)");
        inputPhone = addInput("Phone Number");
        inputAddress = addInput("Address");
        parishSpinner = addSpinner(new ArrayList<>());
        inputFamilyId = addInput("Family ID (Optional)");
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

    private void loadParishes() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            List<Parish> parishes;
            UserRole role = session.getRole();
            if (role == UserRole.PARISH_ADMIN && session.getParishId() != null) {
                parishes = new ArrayList<>();
                Parish parish = db.parishDao().getById(session.getParishId());
                if (parish != null) parishes.add(parish);
            } else if (role == UserRole.CHURCH_MEMBER && session.getParishId() != null) {
                parishes = new ArrayList<>();
                Parish parish = db.parishDao().getById(session.getParishId());
                if (parish != null) parishes.add(parish);
            } else {
                // Read-only view for higher roles — still need to show parish name
                parishes = db.parishDao().getAll();
            }

            List<String> names = new ArrayList<>();
            parishIds.clear();
            for (Parish parish : parishes) {
                names.add(parish.name);
                parishIds.add(parish.id);
            }
            runOnUiThread(() -> parishSpinner.setAdapter(
                    new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names)));
        });
    }

    private void setFormReadOnly() {
        inputFullName.setEnabled(false);
        inputBaptismName.setEnabled(false);
        inputDob.setEnabled(false);
        inputPhone.setEnabled(false);
        inputAddress.setEnabled(false);
        inputFamilyId.setEnabled(false);
        genderSpinner.setEnabled(false);
        parishSpinner.setEnabled(false);
    }

    private void loadExisting() {
        AppDatabase.DB_EXECUTOR.execute(() -> {
            Member member = db.memberDao().getById(editId);
            if (member == null) {
                return;
            }
            runOnUiThread(() -> {
                inputFullName.setText(member.fullName);
                inputBaptismName.setText(member.baptismName);
                genderSpinner.setSelection("FEMALE".equals(member.gender) ? 1 : 0);
                inputDob.setText(member.dateOfBirth);
                inputPhone.setText(member.phoneNumber);
                inputAddress.setText(member.address);
                inputFamilyId.setText(member.familyId);
                parishSpinner.post(() -> {
                    int index = parishIds.indexOf(member.parishId);
                    if (index >= 0) {
                        parishSpinner.setSelection(index);
                    }
                });
            });
        });
    }

    private void save() {
        String fullName = textOf(inputFullName);
        String baptismName = textOf(inputBaptismName);
        if (fullName.isEmpty() || baptismName.isEmpty()) {
            Toast.makeText(this, "Full name and baptism name are required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (parishIds.isEmpty()) {
            Toast.makeText(this, "No parish available", Toast.LENGTH_SHORT).show();
            return;
        }

        long parishId = parishIds.get(parishSpinner.getSelectedItemPosition());
        String gender = genderSpinner.getSelectedItem().toString();
        String familyId = textOf(inputFamilyId);
        if (familyId.isEmpty()) {
            familyId = null;
        }

        String finalFamilyId = familyId;
        AppDatabase.DB_EXECUTOR.execute(() -> {
            if (editId > 0) {
                Member member = db.memberDao().getById(editId);
                long oldParish = member.parishId;
                member.fullName = fullName;
                member.baptismName = baptismName;
                member.gender = gender;
                member.dateOfBirth = textOf(inputDob);
                member.phoneNumber = textOf(inputPhone);
                member.address = textOf(inputAddress);
                member.parishId = parishId;
                member.familyId = finalFamilyId;
                db.memberDao().update(member);
                boolean transferred = oldParish != parishId;
                runOnUiThread(() -> {
                    Toast.makeText(this,
                            transferred ? "Member transferred and saved" : "Member updated",
                            Toast.LENGTH_SHORT).show();
                    finish();
                });
            } else {
                db.memberDao().insert(new Member(
                        fullName, baptismName, gender, textOf(inputDob),
                        textOf(inputPhone), textOf(inputAddress), parishId, finalFamilyId));
                runOnUiThread(() -> {
                    Toast.makeText(this, "Member added", Toast.LENGTH_SHORT).show();
                    finish();
                });
            }
        });
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
