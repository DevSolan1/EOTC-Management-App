package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "woreda_dioceses")
public class WoredaDiocese {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;
    public long zonalId;
    public String contactInfo;

    public WoredaDiocese(String name, long zonalId, String contactInfo) {
        this.name = name;
        this.zonalId = zonalId;
        this.contactInfo = contactInfo;
    }
}
