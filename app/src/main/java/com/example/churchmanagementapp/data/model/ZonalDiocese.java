package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "zonal_dioceses")
public class ZonalDiocese {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;
    public String contactInfo;
    public String address;

    public ZonalDiocese(String name, String contactInfo, String address) {
        this.name = name;
        this.contactInfo = contactInfo;
        this.address = address;
    }
}
