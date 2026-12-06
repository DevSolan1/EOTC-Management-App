package com.example.churchmanagementapp.ui;

import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.db.AppDatabase;
import com.example.churchmanagementapp.data.model.Announcement;
import com.example.churchmanagementapp.data.model.AnnouncementScope;
import com.example.churchmanagementapp.data.model.UserRole;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class AnnouncementFormActivity extends AppCompatActivity {
    private AppDatabase db;
    private SessionManager session;
    private TextInputEditText inputTitle;
    private TextInputEditText inputBody;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_form);

        db = AppDatabase.getInstance(this);
        session = new SessionManager(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        LinearLayout formContainer = findViewById(R.id.formContainer);
        MaterialButton btnSave = findViewById(R.id.btnSave);

        toolbar.setTitle("Publish Announcement");
        toolbar.setNavigationIcon(R.drawable.ic_back);
        toolbar.setNavigationOnClickListener(v -> finish());

        inputTitle = addInput(formContainer, "Title");
        inputBody = addInput(formContainer, "Message");
        inputBody.setMinLines(4);

        String scopeHint = "Will publish as: " + resolveScope().name();
        TextInputLayout hintLayout = new TextInputLayout(this);
        hintLayout.setHint(scopeHint);
        hintLayout.setEnabled(false);
        formContainer.addView(hintLayout);

        btnSave.setText("Publish");
        btnSave.setOnClickListener(v -> publish());
    }

    private TextInputEditText addInput(LinearLayout container, String hint) {
        TextInputLayout layout = new TextInputLayout(this);
        layout.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        layout.setHint(hint);
        layout.setPadding(0, 0, 0, 20);

        TextInputEditText editText = new TextInputEditText(this);
        editText.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        layout.addView(editText);
        container.addView(layout);
        return editText;
    }

    private AnnouncementScope resolveScope() {
        UserRole role = session.getRole();
        switch (role) {
            case HOLY_SYNOD_ADMIN:
                return AnnouncementScope.NATIONAL;
            case ZONAL_ADMIN:
                return AnnouncementScope.ZONAL;
            case WOREDA_ADMIN:
                return AnnouncementScope.WOREDA;
            default:
                return AnnouncementScope.PARISH;
        }
    }

    private void publish() {
        String title = textOf(inputTitle);
        String body = textOf(inputBody);
        if (title.isEmpty() || body.isEmpty()) {
            Toast.makeText(this, "Title and message are required", Toast.LENGTH_SHORT).show();
            return;
        }

        AnnouncementScope scope = resolveScope();
        AppDatabase.DB_EXECUTOR.execute(() -> {
            db.announcementDao().insert(new Announcement(
                    title,
                    body,
                    scope.name(),
                    session.getZonalId(),
                    session.getWoredaId(),
                    session.getParishId(),
                    session.getFullName(),
                    System.currentTimeMillis()
            ));
            runOnUiThread(() -> {
                Toast.makeText(this, "Announcement published", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    private String textOf(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
