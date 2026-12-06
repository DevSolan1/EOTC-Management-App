package com.example.churchmanagementapp.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.example.churchmanagementapp.R;
import com.example.churchmanagementapp.data.SessionManager;
import com.example.churchmanagementapp.data.model.UserRole;
import com.example.churchmanagementapp.ui.fragments.AccountsFragment;
import com.example.churchmanagementapp.ui.fragments.AnnouncementsFragment;
import com.example.churchmanagementapp.ui.fragments.AttendanceFragment;
import com.example.churchmanagementapp.ui.fragments.DashboardFragment;
import com.example.churchmanagementapp.ui.fragments.EventsFragment;
import com.example.churchmanagementapp.ui.fragments.MembersFragment;
import com.example.churchmanagementapp.ui.fragments.ReportsFragment;
import com.example.churchmanagementapp.ui.fragments.StructureFragment;
import com.example.churchmanagementapp.ui.fragments.TransfersFragment;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.navigation.NavigationView;

public class HomeActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private SessionManager sessionManager;
    private MaterialToolbar toolbar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_home);
        drawerLayout = findViewById(R.id.drawerLayout);
        toolbar = findViewById(R.id.toolbar);
        NavigationView navigationView = findViewById(R.id.navigationView);

        setSupportActionBar(toolbar);
        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.nav_open, R.string.nav_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();
        toggle.getDrawerArrowDrawable().setColor(
                getResources().getColor(R.color.white, getTheme()));

        View header = navigationView.getHeaderView(0);
        ((TextView) header.findViewById(R.id.headerName)).setText(sessionManager.getFullName());
        ((TextView) header.findViewById(R.id.headerRole))
                .setText(sessionManager.getRole().getDisplayName());

        configureMenu(navigationView);
        navigationView.setNavigationItemSelectedListener(this);

        if (savedInstanceState == null) {
            navigationView.setCheckedItem(R.id.nav_dashboard);
            openFragment(new DashboardFragment(), "Dashboard");
        }
    }

    /**
     * Show/hide menu items based on role.
     *
     * Visibility rules:
     *   Structure  — Synod, Zonal, Woreda (not Parish Admin, not Member)
     *   Members    — all non-members (Parish Admin = full edit; others = counts/view)
     *   Attendance — all non-members (Parish Admin = record; others = view)
     *   Transfers  — all admins (Parish Admin = request; others = approve)
     *   Accounts   — Synod, Zonal, Woreda (each creates one level below)
     *   Reports    — all non-members
     *   Members    — relabeled "My Profile" for Church Member
     */
    private void configureMenu(NavigationView navigationView) {
        UserRole role = sessionManager.getRole();

        MenuItem structure  = navigationView.getMenu().findItem(R.id.nav_structure);
        MenuItem members    = navigationView.getMenu().findItem(R.id.nav_members);
        MenuItem attendance = navigationView.getMenu().findItem(R.id.nav_attendance);
        MenuItem transfers  = navigationView.getMenu().findItem(R.id.nav_transfers);
        MenuItem accounts   = navigationView.getMenu().findItem(R.id.nav_accounts);
        MenuItem reports    = navigationView.getMenu().findItem(R.id.nav_reports);

        switch (role) {
            case CHURCH_MEMBER:
                structure.setVisible(false);
                attendance.setVisible(false);
                transfers.setVisible(false);
                accounts.setVisible(false);
                reports.setVisible(false);
                members.setTitle("My Profile");
                break;

            case PARISH_ADMIN:
                // Parish Admin does not manage structure units or create accounts
                structure.setVisible(false);
                accounts.setVisible(false);
                break;

            case WOREDA_ADMIN:
            case ZONAL_ADMIN:
                // These roles see everything except they cannot edit members directly
                // (MembersFragment handles showing counts, not personal details)
                break;

            case HOLY_SYNOD_ADMIN:
                // Full access — nothing hidden
                break;
        }
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.nav_dashboard) {
            openFragment(new DashboardFragment(), "Dashboard");

        } else if (id == R.id.nav_structure) {
            openFragment(new StructureFragment(), "Church Structure");

        } else if (id == R.id.nav_members) {
            if (sessionManager.getRole() == UserRole.CHURCH_MEMBER) {
                Intent profile = new Intent(this, MemberFormActivity.class);
                if (sessionManager.getMemberId() != null) {
                    profile.putExtra(MemberFormActivity.EXTRA_ID, sessionManager.getMemberId());
                }
                startActivity(profile);
            } else {
                openFragment(new MembersFragment(), "Members");
            }

        } else if (id == R.id.nav_announcements) {
            openFragment(new AnnouncementsFragment(), "Announcements");

        } else if (id == R.id.nav_events) {
            openFragment(new EventsFragment(), "Events");

        } else if (id == R.id.nav_attendance) {
            openFragment(new AttendanceFragment(), "Attendance");

        } else if (id == R.id.nav_transfers) {
            openFragment(new TransfersFragment(), "Transfers");

        } else if (id == R.id.nav_accounts) {
            openFragment(new AccountsFragment(), "Accounts");

        } else if (id == R.id.nav_reports) {
            openFragment(new ReportsFragment(), "Reports");

        } else if (id == R.id.nav_logout) {
            sessionManager.logout();
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    private void openFragment(Fragment fragment, String title) {
        toolbar.setTitle(title);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.contentContainer, fragment)
                .commit();
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
        } else {
            super.onBackPressed();
        }
    }
}
