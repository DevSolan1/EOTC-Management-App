package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "parishes")
public class Parish {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String name;
    public String address;
    public String priest;
    public long woredaId;

    public Parish(String name, String address, String priest, long woredaId) {
        this.name = name;
        this.address = address;
        this.priest = priest;
        this.woredaId = woredaId;
    }
}
