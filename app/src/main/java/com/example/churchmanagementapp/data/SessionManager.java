package com.example.churchmanagementapp.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.churchmanagementapp.data.model.User;
import com.example.churchmanagementapp.data.model.UserRole;

public class SessionManager {
    private static final String PREFS = "eotc_session";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_FULL_NAME = "full_name";
    private static final String KEY_ROLE = "role";
    private static final String KEY_ZONAL_ID = "zonal_id";
    private static final String KEY_WOREDA_ID = "woreda_id";
    private static final String KEY_PARISH_ID = "parish_id";
    private static final String KEY_MEMBER_ID = "member_id";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public void saveSession(User user) {
        SharedPreferences.Editor editor = prefs.edit()
                .putLong(KEY_USER_ID, user.id)
                .putString(KEY_USERNAME, user.username)
                .putString(KEY_FULL_NAME, user.fullName)
                .putString(KEY_ROLE, user.role);
        putNullableLong(editor, KEY_ZONAL_ID, user.zonalId);
        putNullableLong(editor, KEY_WOREDA_ID, user.woredaId);
        putNullableLong(editor, KEY_PARISH_ID, user.parishId);
        putNullableLong(editor, KEY_MEMBER_ID, user.memberId);
        editor.apply();
    }

    public boolean isLoggedIn() {
        return prefs.contains(KEY_USER_ID);
    }

    public void logout() {
        prefs.edit().clear().apply();
    }

    public long getUserId() {
        return prefs.getLong(KEY_USER_ID, -1);
    }

    public String getFullName() {
        return prefs.getString(KEY_FULL_NAME, "");
    }

    public String getUsername() {
        return prefs.getString(KEY_USERNAME, "");
    }

    public UserRole getRole() {
        String role = prefs.getString(KEY_ROLE, UserRole.CHURCH_MEMBER.name());
        return UserRole.valueOf(role);
    }

    public Long getZonalId() {
        return getNullableLong(KEY_ZONAL_ID);
    }

    public Long getWoredaId() {
        return getNullableLong(KEY_WOREDA_ID);
    }

    public Long getParishId() {
        return getNullableLong(KEY_PARISH_ID);
    }

    public Long getMemberId() {
        return getNullableLong(KEY_MEMBER_ID);
    }

    private void putNullableLong(SharedPreferences.Editor editor, String key, Long value) {
        if (value == null) {
            editor.remove(key);
        } else {
            editor.putLong(key, value);
        }
    }

    private Long getNullableLong(String key) {
        if (!prefs.contains(key)) {
            return null;
        }
        return prefs.getLong(key, -1);
    }
}
