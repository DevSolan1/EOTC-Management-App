package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "attendance_records",
        indices = {@Index(value = {"eventId", "memberId"}, unique = true)}
)
public class AttendanceRecord {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public long eventId;
    public long memberId;
    public boolean present;
    public long recordedAt;

    public AttendanceRecord(long eventId, long memberId, boolean present, long recordedAt) {
        this.eventId = eventId;
        this.memberId = memberId;
        this.present = present;
        this.recordedAt = recordedAt;
    }
}
