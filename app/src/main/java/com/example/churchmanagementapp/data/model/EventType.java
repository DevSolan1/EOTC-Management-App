package com.example.churchmanagementapp.data.model;

public enum EventType {
    HOLY_DAY("Holy Day"),
    CONFERENCE("Conference"),
    TRAINING("Training Program"),
    YOUTH_EVENT("Youth Event"),
    PARISH_MEETING("Parish Meeting"),
    SUNDAY_SERVICE("Sunday Service");

    private final String displayName;

    EventType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    public boolean isAttendanceType() {
        return this == SUNDAY_SERVICE
                || this == PARISH_MEETING
                || this == TRAINING
                || this == YOUTH_EVENT
                || this == CONFERENCE
                || this == HOLY_DAY;
    }
}
