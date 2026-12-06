package com.example.churchmanagementapp.data.model;

public enum UserRole {
    HOLY_SYNOD_ADMIN("Holy Synod Administrator"),
    ZONAL_ADMIN("Zonal Diocese Administrator"),
    WOREDA_ADMIN("Woreda Diocese Administrator"),
    PARISH_ADMIN("Parish Administrator"),
    CHURCH_MEMBER("Church Member");

    private final String displayName;

    UserRole(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
