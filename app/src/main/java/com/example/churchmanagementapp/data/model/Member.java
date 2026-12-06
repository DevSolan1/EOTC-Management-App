package com.example.churchmanagementapp.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "members")
public class Member {
    @PrimaryKey(autoGenerate = true)
    public long id;

    public String fullName;
    public String baptismName;
    public String gender;
    public String dateOfBirth;
    public String phoneNumber;
    public String address;
    public long parishId;
    public String familyId;

    public Member(String fullName, String baptismName, String gender, String dateOfBirth,
                  String phoneNumber, String address, long parishId, String familyId) {
        this.fullName = fullName;
        this.baptismName = baptismName;
        this.gender = gender;
        this.dateOfBirth = dateOfBirth;
        this.phoneNumber = phoneNumber;
        this.address = address;
        this.parishId = parishId;
        this.familyId = familyId;
    }
}
