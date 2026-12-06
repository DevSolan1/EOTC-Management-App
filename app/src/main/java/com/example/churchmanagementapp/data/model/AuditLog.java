package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Audit log entry. Currently used to record Holy Synod member-record views.
 */
@Entity(tableName = "audit_logs")
public class AuditLog {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String action;       // e.g. "VIEW_MEMBER"
    public String performedBy;  // fullName of the user
    public String targetType;   // e.g. "Member"
    public long targetId;
    public long timestamp;

    public AuditLog(String action, String performedBy, String targetType,
                    long targetId, long timestamp) {
        this.action = action;
        this.performedBy = performedBy;
        this.targetType = targetType;
        this.targetId = targetId;
        this.timestamp = timestamp;
    }
}
