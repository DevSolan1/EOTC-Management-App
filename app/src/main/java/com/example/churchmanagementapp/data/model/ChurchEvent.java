package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "church_events")
public class ChurchEvent {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String title;
    public String eventType;
    public String eventDate;
    public String location;
    public String description;
    public Long zonalId;
    public Long woredaId;
    public Long parishId;
    public String createdBy;

    public ChurchEvent(String title, String eventType, String eventDate, String location,
                       String description, Long zonalId, Long woredaId, Long parishId, String createdBy) {
        this.title = title;
        this.eventType = eventType;
        this.eventDate = eventDate;
        this.location = location;
        this.description = description;
        this.zonalId = zonalId;
        this.woredaId = woredaId;
        this.parishId = parishId;
        this.createdBy = createdBy;
    }

    public EventType getEventType() {
        return EventType.valueOf(eventType);
    }
}
