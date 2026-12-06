package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "announcements")
public class Announcement {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;
    public String body;
    public String scope;
    public Long zonalId;
    public Long woredaId;
    public Long parishId;
    public String createdBy;
    public long createdAt;

    public Announcement(String title, String body, String scope, Long zonalId,
                        Long woredaId, Long parishId, String createdBy, long createdAt) {
        this.title = title;
        this.body = body;
        this.scope = scope;
        this.zonalId = zonalId;
        this.woredaId = woredaId;
        this.parishId = parishId;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }
}
